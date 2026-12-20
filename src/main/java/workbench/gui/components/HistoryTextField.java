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
package workbench.gui.components;

import java.awt.Component;
import java.awt.event.KeyListener;
import java.util.List;
import java.util.stream.Collectors;

import javax.swing.ComboBoxEditor;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JComboBox;
import javax.swing.JTextField;

import workbench.interfaces.PropertyStorage;
import workbench.resource.Settings;

import workbench.util.CsvLineParser;
import workbench.util.FixedSizeList;
import workbench.util.QuoteEscapeType;
import workbench.util.StringUtil;

public class HistoryTextField
  extends JComboBox
{
  private String propName;
  private FixedSizeList<String> historyValues;
  private TextComponentMouseListener contextMenu;

  public HistoryTextField()
  {
    this(null);
  }

  public HistoryTextField(String prop)
  {
    super();
    setEditable(true);
    setSettingsProperty(prop);
    contextMenu = new TextComponentMouseListener();

    // The wrapper prevents the editor from selecting the text
    // when a new item is set via setSelectedItem() or setText()
    ComboBoxEditor myEditor = getEditor();
    ComboboxEditorWrapper wrapper = new ComboboxEditorWrapper(myEditor);
    setEditor(wrapper);

    getEditor().getEditorComponent().addMouseListener(contextMenu);
    getEditor().getEditorComponent().setFocusTraversalKeysEnabled(true);
    setFocusTraversalKeysEnabled(true);
  }

  public void dispose()
  {
    historyValues.clear();
    ComboBoxEditor ed = getEditor();
    if (ed != null)
    {
      Component comp = ed.getEditorComponent();
      if (comp != null)
      {
        comp.removeMouseListener(contextMenu);
        KeyListener[] keyListeners = comp.getKeyListeners();
        for (KeyListener l : keyListeners)
        {
          comp.removeKeyListener(l);
        }
      }
    }
    contextMenu.dispose();
  }

  public void setSettingsProperty(String prop)
  {
    propName = prop;
    int maxHistorySize = Settings.getInstance().getIntProperty("workbench.history." + propName + ".size", 25);
    historyValues = new FixedSizeList<>(maxHistorySize);
  }

  public void selectAll()
  {
    Component comp = getEditor().getEditorComponent();
    if (comp instanceof JTextField text)
    {
      text.select(0, text.getText().length());
    }
  }

  public void setColumns(int cols)
  {
    StringBuilder b = new StringBuilder(cols);
    for (int i=0; i < cols; i++) b.append('w');
    this.setPrototypeDisplayValue(b);
  }

  public void setText(String s)
  {
    if (!StringUtil.equalString(s, getText()))
    {
      setSelectedItem(s);
    }
  }

  public String getEditorText()
  {
    Component comp = getEditor().getEditorComponent();
    if (comp instanceof JTextField tf)
    {
      return tf.getText();
    }
    return (String)getEditor().getItem();
  }

  public String getText()
  {
    Object item = getSelectedItem();
    if (item != null) return (String)item;

    item = getEditor().getItem();
    if (item != null) return (String)item;

    Component comp = getEditor().getEditorComponent();
    if (comp instanceof JTextField tf)
    {
      return tf.getText();
    }
    return null;
  }

  public void saveSettings(PropertyStorage props, String prefix)
  {
    props.setProperty(prefix + propName + ".history", getSettingsString());
    props.setProperty(prefix + propName + ".lastvalue", this.getText());
  }

  private String getSettingsString()
  {
    return historyValues.
        stream().
        filter(s -> s != null).
        map(s -> '"' + s.replace("\"", "\\\"") + '"').
        collect(Collectors.joining(";"));
  }

  public void restoreSettings(PropertyStorage props, String prefix)
  {
    String s = props.getProperty(prefix + propName + ".history", "");
    CsvLineParser parser = new CsvLineParser(";", '"');
    parser.setQuoteEscaping(QuoteEscapeType.escape);
    parser.setReturnEmptyStrings(false);
    parser.setLine(s);
    parser.setTrimValues(true);
    List<String> values = parser.getAllElements();

    List<String> l = StringUtil.stringToList(s, ";", true, true);
    this.setText("");
    this.historyValues.clear();
    this.historyValues.addAll(values);
    this.updateModel();
    String lastValue = props.getProperty(prefix + propName + ".lastvalue", null);

    if (lastValue != null)
    {
      setText(lastValue);
    }
  }

  public void restoreSettings()
  {
    restoreSettings(Settings.getInstance(), "workbench.quickfilter.");
  }

  public void saveSettings()
  {
    saveSettings(Settings.getInstance(), "workbench.quickfilter." );
  }

  public void storeCurrent()
  {
    addToHistory(getText());
  }

  public void addToHistory(String s)
  {
    if (StringUtil.isEmpty(s)) return;
    s = s.trim();
    Object item = getSelectedItem();
    historyValues.addEntry(s);
    updateModel();
    setSelectedItem(item);
  }

  private void updateModel()
  {
    DefaultComboBoxModel model = new DefaultComboBoxModel();
    for (String entry : this.historyValues.getEntries())
    {
      model.addElement(entry);
    }
    setModel(model);
  }

}
