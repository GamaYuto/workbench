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
package workbench.gui.actions;

import java.awt.event.ActionEvent;
import java.util.function.Supplier;
import java.util.stream.IntStream;

import javax.swing.ListSelectionModel;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;

import workbench.interfaces.WbProcedurePanelAction;
import workbench.resource.Settings;

import workbench.db.ProcedureDefinition;
import workbench.db.WbConnection;

import workbench.util.WbThread;

/**
 * {@link WbAction} to execute {@link WbProcedurePanelAction} commands
 * @author Andreas Krist
 */
public class WbPluginProcedurePanelAction
   extends WbAction implements ListSelectionListener
{
   private final WbProcedurePanelAction ppAction;
   private final String label;
   private final Supplier<ProcedureDefinition> procedureSelectionSupplier;
   private final WbConnection connection;

   /**
    * Constructor
    * @param ppAction The {@link WbProcedurePanelAction} to execute
    * @param connection The currently used workbench connection
    * @param language The configured language
    * @param procedureSelectionSupplier
    */
   public WbPluginProcedurePanelAction(final WbProcedurePanelAction ppAction, WbConnection connection, Supplier<ProcedureDefinition> procedureSelectionSupplier)
   {
      this.ppAction = ppAction;
      this.connection = connection;
      this.procedureSelectionSupplier = procedureSelectionSupplier;

      this.label = ppAction.getLabel(Settings.getInstance().getLanguage());

      this.setEnabled(false);
      this.setMenuText(label);
   }

   @Override
   public void executeAction(ActionEvent event)
   {
      WbThread.startVirtualThread("Executing " + this.label, () ->  {
         ProcedureDefinition procedureDefinition = this.procedureSelectionSupplier.get();
         procedureDefinition.getParameters(this.connection);

         ppAction.execute(event, this.connection, procedureDefinition);
      });
   }

   @Override
   public void valueChanged(ListSelectionEvent e)
   {
      ListSelectionModel lsm = (ListSelectionModel) e.getSource();
      this.setEnabled(!lsm.isSelectionEmpty() && IntStream.range(e.getFirstIndex(), e.getLastIndex() + 1)
                                                          .filter(lsm::isSelectedIndex)
                                                          .count() == 1);
   }
}