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
package workbench.interfaces;

import java.awt.event.ActionEvent;
import java.util.Locale;

import javax.swing.SwingUtilities;

import workbench.db.ProcedureDefinition;
import workbench.db.WbConnection;

/**
 * Interface for Procedure Panel Actions
 * @author Andreas Krist
 */
public interface WbProcedurePanelAction
{
   /**
    * Implementations must return the name/label of the procedure action
    * @param language
    * @return
    */
   String getLabel(Locale language);
   
   /**
    * Executes the plug-in command. 
    * <br> <b>Note</b>: The code is executed in a thread, to access the UI thread use {@link SwingUtilities#invokeLater(Runnable)}
    * @param event The event for the action
    * @param wbConnection The workbench database connection
    * @param procedureDefinition The definition of the selected procedure
    */
   void execute(ActionEvent event, WbConnection wbConnection, ProcedureDefinition procedureDefinition);
}
