/*
 * This file is part of SQL Workbench/J, https://www.sql-workbench.eu
 *
 * Copyright 2002-2026 Thomas Kellerer
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package workbench.db;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import workbench.interfaces.ScriptGenerationMonitor;
import workbench.interfaces.Scripter;
import workbench.interfaces.ScripterOutput;
import workbench.log.CallerInfo;
import workbench.log.LogMgr;
import workbench.resource.DbExplorerSettings;
import workbench.resource.ResourceMgr;
import workbench.resource.Settings;

import workbench.gui.dbobjects.ExplorerUtils;

import workbench.sql.DelimiterDefinition;
import workbench.sql.annotations.BookmarkAnnotation;

import workbench.util.CollectionUtil;
import workbench.util.ExceptionUtil;
import workbench.util.SqlUtil;
import workbench.util.StringBuilderOutput;
import workbench.util.StringUtil;

public class ObjectScripter
  implements Scripter
{
  public static final String TYPE_TABLE = "table";
  public static final String TYPE_TYPE = "type";
  public static final String TYPE_RULE = "rule";
  public static final String TYPE_VIEW = "view";
  public static final String TYPE_SYNONYM = "synonym";
  public static final String TYPE_INSERT = "insert";
  public static final String TYPE_UPDATE = "update";
  public static final String TYPE_SELECT = "select";
  public static final String TYPE_PROC = "procedure";
  public static final String TYPE_PACKAGE = "package";
  public static final String TYPE_FUNC = "function";
  public static final String TYPE_TRG = "trigger";
  public static final String TYPE_DOMAIN = "domain";
  public static final String TYPE_ENUM = "enum";
  public static final String TYPE_MVIEW = DbMetadata.MVIEW_NAME.toLowerCase();

  private List<? extends DbObject> objectList;
  private ScriptGenerationMonitor progressMonitor;
  private WbConnection dbConnection;
  private boolean cancel;
  private String nl = Settings.getInstance().getInternalEditorLineEnding();
  private Collection<String> commitTypes;
  private boolean commitNeeded;
  private boolean includeCommitIfNeeded = true;
  private boolean useSeparator;
  private boolean includeDrop;
  private boolean includeGrants = true;
  private boolean includeForeignKeys = true;
  private Collection<String> typesWithoutSeparator;
  private String sequenceType;
  private String synonymType = TYPE_SYNONYM;
  private GenericObjectDropper dropper;
  private boolean extractPackageProcedure;
  private boolean needsAlternateDelimiter;
  private Set<String> additionalTableTypes = CollectionUtil.caseInsensitiveSet();
  private Set<String> additionalViewTypes = CollectionUtil.caseInsensitiveSet();
  private Set<String> typesToGenerate = CollectionUtil.caseInsensitiveSet();
  private Map<ScriptSection, List<String>> additionalSQL = new EnumMap<>(ScriptSection.class);
  private int currentObject;
  private int totalObjects;
  private ScripterOutput output;
  private boolean endTransaction;
  private DelimiterDefinition delimiterToUse;

  public ObjectScripter(List<? extends DbObject> objects, WbConnection aConnection)
  {
    this.objectList = objects;
    this.dbConnection = aConnection;
    totalObjects = objectList.size();

    SequenceReader reader = aConnection.getMetadata().getSequenceReader();
    if (reader != null)
    {
      sequenceType = reader.getSequenceTypeName();
    }

    SynonymReader synReader = aConnection.getMetadata().getSynonymReader();
    if (synReader != null)
    {
      synonymType = synReader.getSynonymTypeName();
    }

    additionalTableTypes.addAll(dbConnection.getMetadata().getTableTypes());
    additionalViewTypes.addAll(dbConnection.getDbSettings().getViewTypes());

    additionalViewTypes.remove(TYPE_VIEW);
    additionalTableTypes.remove(TYPE_TABLE);

    commitTypes = CollectionUtil.caseInsensitiveSet(TYPE_TABLE, TYPE_VIEW, TYPE_PACKAGE, TYPE_PROC, TYPE_FUNC, TYPE_TRG, TYPE_DOMAIN, TYPE_ENUM, TYPE_TYPE, TYPE_RULE);
    commitTypes.addAll(additionalTableTypes);

    if (sequenceType != null)
    {
      commitTypes.add(sequenceType.toLowerCase());
    }

    if (synonymType != null)
    {
      commitTypes.add(synonymType.toLowerCase());
    }

    useSeparator = DbExplorerSettings.getGenerateScriptSeparator();

    typesWithoutSeparator = CollectionUtil.caseInsensitiveSet(TYPE_SELECT, TYPE_INSERT, TYPE_UPDATE);
    dropper = new GenericObjectDropper(dbConnection);
    dropper.setCascade(true);

    for (DbObject dbo : objects)
    {
      typesToGenerate.add(dbo.getObjectType());
    }

    Set<String> altDelimTypes = aConnection.getDbSettings().getTypesRequiringAlternateDelimiter();
    for (String type : altDelimTypes)
    {
      if (typesToGenerate.contains(type))
      {
        needsAlternateDelimiter = true;
        break;
      }
    }
  }

  public void setDelimiterToUse(DelimiterDefinition delimiter)
  {
    delimiterToUse = delimiter;
  }

  public void setIncludeCommit(boolean flag)
  {
    includeCommitIfNeeded = flag;
  }

  @Override
  public WbConnection getCurrentConnection()
  {
    return dbConnection;
  }

  @Override
  public void setEndTransaction(boolean flag)
  {
    endTransaction = flag;
  }

  public void setIncludeForeignKeys(boolean flag)
  {
    includeForeignKeys = flag;
  }

  public void setIncludeGrants(boolean flag)
  {
    this.includeGrants = flag;
  }

  public void setIncludeDrop(boolean flag)
  {
    includeDrop = flag;
  }

  public void setUseSeparator(boolean flag)
  {
    this.useSeparator = flag;
  }

  @Override
  public void setProgressMonitor(ScriptGenerationMonitor aMonitor)
  {
    this.progressMonitor = aMonitor;
  }

  public String getScript()
  {
    output = new StringBuilderOutput(totalObjects * 50);
    generateScript();
    return output.toString();
  }

  @Override
  public void setTextOutput(ScripterOutput out)
  {
    output = out;
  }

  @Override
  public boolean isCancelled()
  {
    return this.cancel;
  }

  @Override
  public void generateScript()
  {
    try
    {
      currentObject = 1;

      this.dbConnection.setBusy(true);
      this.cancel = false;

      generateIfNeeded(sequenceType);
      generateIfNeeded(TYPE_ENUM);
      generateIfNeeded(TYPE_TYPE);
      generateIfNeeded(TYPE_DOMAIN);
      generateIfNeeded(TYPE_TABLE);

      for (String type : additionalTableTypes)
      {
        if (cancel) break;
        generateIfNeeded(type);
      }

      appendSectionSQL(ScriptSection.AfterAllTables);

      if (!cancel && includeForeignKeys)
      {
        this.generateForeignKeys();
      }

      generateIfNeeded(TYPE_VIEW);

      for (String type : additionalViewTypes)
      {
        if (cancel) break;
        generateIfNeeded(type);
      }

      generateIfNeeded(synonymType);
      generateIfNeeded(TYPE_MVIEW);
      generateIfNeeded(TYPE_INSERT);
      generateIfNeeded(TYPE_UPDATE);
      generateIfNeeded(TYPE_SELECT);
      generateIfNeeded(TYPE_FUNC);
      generateIfNeeded(TYPE_PROC);
      generateIfNeeded(TYPE_PACKAGE);
      generateIfNeeded(TYPE_TRG);
      generateIfNeeded(TYPE_RULE);

      // everything else
      for (String type : typesToGenerate)
      {
        if (cancel) break;
        this.appendObjectType(type);
      }
    }
    catch (Exception ex)
    {
      LogMgr.logError(new CallerInfo(){}, "Could not generate script", ex);
    }
    finally
    {
      this.dbConnection.setBusy(false);
      if (endTransaction)
      {
        ExplorerUtils.endTransaction(dbConnection);
      }
    }

    if (includeCommitIfNeeded && commitNeeded && this.dbConnection.generateCommitForDDL())
    {
      output.sectionStart(ScriptSection.End);
      output.append(nl);
      output.append("COMMIT");
      DelimiterDefinition delim = getDelimiter();
      output.append(delim.getScriptText());
      output.sectionEnd(ScriptSection.End);
    }
    output.scriptingFinished();
  }

  private void appendSectionSQL(ScriptSection section)
  {
    List<String> sectionScript = additionalSQL.get(section);
    if (sectionScript != null)
    {
      output.sectionStart(section);
      for (String sql : sectionScript)
      {
        output.append(sql);
        if (!StringUtil.endsWith(sql, nl))
        {
          output.append(nl);
        }
      }
      output.append(nl);
      output.sectionEnd(section);
    }
  }

  private void generateIfNeeded(String type)
  {
    if (type == null) return;
    if (cancel) return;

    if (typesToGenerate.contains(type))
    {
      appendObjectType(type);
      typesToGenerate.remove(type);
    }
  }

  private DelimiterDefinition getDelimiter()
  {
    if (delimiterToUse != null) return delimiterToUse;

    if (needsAlternateDelimiter)
    {
      return Settings.getInstance().getAlternateDelimiter(dbConnection, DelimiterDefinition.STANDARD_DELIMITER);
    }
    return DelimiterDefinition.STANDARD_DELIMITER;
  }

  public void setShowPackageProcedureOnly(boolean flag)
  {
    this.extractPackageProcedure = flag;
  }

  @Override
  public void cancel()
  {
    this.cancel = true;
  }

  private boolean isTable(DbObject dbo)
  {
    return dbo.getObjectType().equalsIgnoreCase(TYPE_TABLE) || additionalTableTypes.contains(dbo.getObjectType());
  }

  public void generateForeignKeys()
  {
    generateForeignKeys(true, false);
  }

  public void generateForeignKeys(boolean outgoingFK, boolean incomingFK)
  {
    List<TableIdentifier> toProcess = objectList.
      stream().
      filter(t -> isTable(t)).
      filter(TableIdentifier.class::isInstance).
      map(TableIdentifier.class::cast).
      toList();

    if (toProcess.isEmpty()) return;

    if (this.progressMonitor != null)
    {
      this.progressMonitor.setCurrentObject(ResourceMgr.getString("TxtScriptProcessFk"), -1, -1);
    }

    output.sectionStart(ScriptSection.BeforeForeignKeys);

    if (useSeparator)
    {
      output.append("-- BEGIN FOREIGN KEYS --");
    }

    TableSourceBuilder builder = TableSourceBuilderFactory.getBuilder(dbConnection);
    for (TableIdentifier tbl : toProcess)
    {
      if (cancel) break;

      tbl.adjustCase(this.dbConnection);
      if (outgoingFK)
      {
        StringBuilder source = builder.getFkSource(tbl);
        if (source != null && source.length() > 0)
        {
          output.append(nl);
          output.append(source);
        }
      }
      if (incomingFK)
      {
        TableDependency deps = new TableDependency(dbConnection, tbl);
        deps.setRetrieveDirectChildrenOnly(true);
        deps.readTreeForChildren();

        List<DependencyNode> nodes = deps.getIncomingForeignKeys();
        for (DependencyNode node : nodes)
        {
          // The TableSourceBuilder only deals with outgoing foreign keys, so we need to adjust
          // the DependencyNode direction
          DependencyNode swapped = node.swapDirection();
          StringBuilder fkSource = builder.getFkSource(node.getTable(), List.of(swapped), false);
          output.append(fkSource);
        }
      }
    }

    if (useSeparator)
    {
      output.append("-- END FOREIGN KEYS --");
      output.append(nl);
    }
    output.append(nl);
    output.sectionEnd(ScriptSection.BeforeForeignKeys);
  }

  private void appendObjectType(String typeToShow)
  {
    List<? extends DbObject> toProcess = objectList.stream().
      filter(dbo -> dbo.getObjectType().equalsIgnoreCase(typeToShow)).toList();

    SequenceReader seqReader = dbConnection.getMetadata().getSequenceReader();
    output.objectTypeStarting(typeToShow);

    for (DbObject dbo : toProcess)
    {
      if (cancel) break;

      String type = dbo.getObjectType();

      CharSequence source = null;

      if (this.progressMonitor != null)
      {
        this.progressMonitor.setCurrentObject(dbo.getObjectName(), currentObject++, totalObjects);
      }
      output.objectStart(dbo);
      boolean isCompleteProcedure = true;
      try
      {
        if (dbo instanceof TableIdentifier tbl)
        {
          // do not generate foreign keys now, they should be generated at the end after all tables
          source = adjustDelimiter(tbl.getSource(dbConnection, false, includeGrants));
        }
        else if (dbo instanceof SequenceDefinition seq)
        {
          GenerationOptions opt = new GenerationOptions(false, includeGrants);
          seqReader.readDetails(seq);
          source = adjustDelimiter(seqReader.getSequenceSource(seq, opt));
          List<String> sectionScript = additionalSQL.computeIfAbsent(ScriptSection.AfterAllTables, k -> new ArrayList<>());
          sectionScript.add(seq.getPostCreationSQL());
        }
        else
        {
          source = dbo.getSource(dbConnection);
          if (dbo instanceof ProcedureDefinition && extractPackageProcedure)
          {
            ProcedureDefinition def = (ProcedureDefinition)dbo;
            if (def.isPackageProcedure())
            {
              ProcedureReader reader = ReaderFactory.getProcedureReader(dbConnection.getMetadata());
              CharSequence procSrc = reader.getPackageProcedureSource(def);
              if (procSrc != null)
              {
                source = procSrc;
                isCompleteProcedure = false;
              }
            }
          }
          else
          {
            source = adjustDelimiter(source);
          }
        }

        // if this is a procedure that is part of a package
        // and only the procedure is shown, the script isn't useful anyway
        // so it makes no sense to append a commit
        if (isCompleteProcedure)
        {
          commitNeeded = commitNeeded || commitTypes.contains(type.toLowerCase());
        }
      }
      catch (Exception e)
      {
        output.append("\nError creating script for ");
        output.append(dbo.getObjectName());
        output.append(" ");
        output.append(ExceptionUtil.getDisplay(e));
      }

      if (source != null && source.length() > 0)
      {
        boolean writeSeparator = useSeparator && !typesWithoutSeparator.contains(type) && this.objectList.size() > 1;
        if (writeSeparator)
        {
          output.append("-- @" + BookmarkAnnotation.ANNOTATION + " " + type + " " + dbo.getObjectName() + nl);
        }

        if (includeDrop)
        {
          CharSequence drop = dropper.getDropForObject(dbo);
          if (drop != null && drop.length() > 0)
          {
            output.append(drop);
            DelimiterDefinition delim = getDelimiter();
            if (!delim.terminatesScript(drop.toString(), false, '"'))
            {
              output.append(delim.getScriptText());
            }
            output.append(nl);
          }
        }
        output.append(source);

        if (!StringUtil.endsWith(source, nl))
        {
          output.append(nl);
        }

        if (writeSeparator)
        {
          output.append("-- END " + type + " " + dbo.getObjectName() + nl);
        }
        output.objectEnd(dbo);
      }
    }
    output.objectTypeFinished(typeToShow);
  }

  private CharSequence adjustDelimiter(CharSequence source)
  {
    if (source == null) return source;
    if (delimiterToUse == null) return source;
    if (delimiterToUse.isStandard()) return source;

    String sql = SqlUtil.trimSemicolon(source.toString());
    return sql + delimiterToUse.getScriptText();
  }
}
