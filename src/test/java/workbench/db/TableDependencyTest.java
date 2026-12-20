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

import java.sql.Statement;
import java.util.List;

import workbench.TestUtil;
import workbench.WbTestCase;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class TableDependencyTest
  extends WbTestCase
{
  public TableDependencyTest()
  {
    super("TableDependencyTest");
  }

  protected WbConnection createRegularDB()
    throws Exception
  {
    TestUtil util = new TestUtil("dependencyTest");
    WbConnection dbConn = util.getConnection();
    String script =
    """
    CREATE TABLE base
    (
       id1  INTEGER NOT NULL,
       id2  INTEGER NOT NULL,
       primary key (id1, id2)
    );
    CREATE TABLE child1
    (
       id          INTEGER NOT NULL PRIMARY KEY,
       base_id1    INTEGER NOT NULL,
       base_id2    INTEGER NOT NULL,
       FOREIGN KEY (base_id1, base_id2) REFERENCES base (id1,id2)
    );
    CREATE TABLE child2
    (
       id          INTEGER NOT NULL PRIMARY KEY,
       base_id1    INTEGER NOT NULL,
       base_id2    INTEGER NOT NULL,
       FOREIGN KEY (base_id1, base_id2) REFERENCES base (id1,id2)
    );
    CREATE TABLE child2_detail
    (
       id          INTEGER NOT NULL PRIMARY KEY,
       child_id    INTEGER NOT NULL,
       FOREIGN KEY (child_id) REFERENCES child2 (id)
    );
    CREATE TABLE child1_detail
    (
       id          INTEGER NOT NULL PRIMARY KEY,
       child1_id    INTEGER NOT NULL,
       FOREIGN KEY (child1_id) REFERENCES child1 (id)
    );
    CREATE TABLE child1_detail2
    (
       id          INTEGER NOT NULL PRIMARY KEY,
       detail_id    INTEGER NOT NULL,
       FOREIGN KEY (detail_id) REFERENCES child1_detail (id)
    );
    commit;
    """;
    TestUtil.executeScript(dbConn, script);
    return dbConn;
  }

  @AfterEach
  public void tearDown()
    throws Exception
  {
    ConnectionMgr.getInstance().disconnectAll();
  }

  @Test
  public void testMultiSchema()
    throws Exception
  {
    TestUtil util = getTestUtil();
    WbConnection dbConn = util.getConnection();
    String script =
      """
      create schema one;
      create schema two;
      create table one.t1 (id integer not null primary key);
      create table one.t2 (id integer not null primary key, t1_id integer not null references one.t1(id));
      create table two.t3 (id integer not null primary key, t2_id integer not null references one.t2(id));
      commit;""";
    TestUtil.executeScript(dbConn, script);
    try
    {
      TableIdentifier base = new DbObjectFinder(dbConn).findTable(new TableIdentifier("ONE.T1"));
      TableDependency dep = new TableDependency(dbConn, base);
      dep.setRetrieveDirectChildrenOnly(false);
      dep.readTreeForChildren();
      DependencyNode root = dep.getRootNode();
      assertNotNull(root);

      List<DependencyNode> l1 = root.getChildren();
      assertNotNull(l1);
      assertEquals(1, l1.size());

      DependencyNode c1 = l1.get(0);
      assertNotNull(c1);
      assertEquals("T2", c1.getTable().getTableName());

      List<DependencyNode> l2 = c1.getChildren();
      assertNotNull(l2);
      assertEquals(1, l2.size());
      DependencyNode c2 = l2.get(0);
      assertNotNull(c2);
      assertEquals("T3", c2.getTable().getTableName());
    }
    finally
    {
      ConnectionMgr.getInstance().disconnectAll();
    }
  }

  @Test
  public void testDependency()
    throws Exception
  {
    try
    {
      WbConnection dbConn = createRegularDB();
      TableIdentifier base = new DbObjectFinder(dbConn).findTable(new TableIdentifier("BASE"));

      TableDependency dep = new TableDependency(dbConn, base);
      dep.readTreeForChildren();
      DependencyNode root = dep.getRootNode();
      assertNotNull(root);
      List<DependencyNode> leafs = dep.getLeafs();
      for (DependencyNode node : leafs)
      {
        int level = node.getLevel();
        String tbl = node.getTable().getTableName();
        if (tbl.equalsIgnoreCase("base"))
        {
          assertEquals(0, level);
        }
        if (tbl.equalsIgnoreCase("child1") || tbl.equalsIgnoreCase("child2"))
        {
          assertEquals(1, level);
        }
        if (tbl.equalsIgnoreCase("child1_detail") || tbl.equalsIgnoreCase("child2_detail"))
        {
          assertEquals(2, level);
        }
      }
    }
    finally
    {
      ConnectionMgr.getInstance().disconnectAll();
    }
  }

  protected WbConnection createTwoLevelCycleDB()
    throws Exception
  {
    TestUtil util = new TestUtil("dependencyCycleTest");
    WbConnection dbConn = util.getConnection();
    Statement stmt = dbConn.createStatement();

    String sql = null;

    sql =
      """
      CREATE TABLE base
      (
         id INTEGER NOT NULL PRIMARY KEY
      )
      """;
    stmt.executeUpdate(sql);

    sql =
      """
      CREATE TABLE tbl1
      (
        id          INTEGER NOT NULL PRIMARY KEY,
        base_id     INTEGER,
        tbl2_id     integer,
        foreign key (base_id) references base (id) );
      """;
    stmt.executeUpdate(sql);

    sql =
      """
      CREATE TABLE tbl2
      (
        id          INTEGER NOT NULL PRIMARY KEY,
        tbl1_id     integer
      )
      """;
    stmt.executeUpdate(sql);

    sql = "alter table tbl1 add foreign key (tbl2_id) references tbl2 (id)";
    stmt.executeUpdate(sql);

    sql = "alter table tbl2 add foreign key (tbl1_id) references tbl1 (id)";
    stmt.executeUpdate(sql);

    return dbConn;
  }

  @Test
  public void testCycle()
    throws Exception
  {
    try
    {
      WbConnection con = createTwoLevelCycleDB();
      TableIdentifier tbl = new TableIdentifier("base");
      TableDependency dep = new TableDependency(con, tbl);
      dep.readTreeForChildren();
      assertEquals(false, dep.wasAborted());
      assertNotNull(dep.getRootNode());
    }
    finally
    {
      ConnectionMgr.getInstance().disconnectAll();
    }
  }

  protected WbConnection createSingleLevelCycleDB()
    throws Exception
  {
    TestUtil util = new TestUtil("dependencyCycleTest");
    WbConnection dbConn = util.getConnection();
    Statement stmt = dbConn.createStatement();

    String sql = null;

    sql =
      """
      CREATE TABLE tbl1
      (
        id          INTEGER NOT NULL PRIMARY KEY,
        tbl2_id     integer
      )
      """;
    stmt.executeUpdate(sql);

    sql =
      """
      CREATE TABLE tbl2
      (
        id       INTEGER NOT NULL PRIMARY KEY,
        tbl1_id  integer )
      """;
    stmt.executeUpdate(sql);

    sql = "alter table tbl1 add foreign key (tbl2_id) references tbl2 (id)";
    stmt.executeUpdate(sql);

    sql = "alter table tbl2 add foreign key (tbl1_id) references tbl1 (id)";
    stmt.executeUpdate(sql);

    return dbConn;
  }

  @Test
  public void testDirectCycle()
    throws Exception
  {
    try
    {
      WbConnection con = createSingleLevelCycleDB();
      TableIdentifier tbl = new TableIdentifier("tbl1");
      TableDependency dep = new TableDependency(con, tbl);
      dep.readTreeForChildren();
      assertEquals(false, dep.wasAborted());
      assertNotNull(dep.getRootNode());
    }
    finally
    {
      ConnectionMgr.getInstance().disconnectAll();
    }
  }

  @Test
  public void testIndirectCycle()
    throws Exception
  {
    String sql =
      """
      CREATE TABLE user_account (
        id integer NOT NULL ,
        createdById integer DEFAULT NULL,
        createdWorkstationId integer DEFAULT NULL,
        lastChangedById integer DEFAULT NULL,
        lastChangedWorkstationId integer DEFAULT NULL,
        PRIMARY KEY (id)
      );

      CREATE TABLE workstation (
        id integer NOT NULL ,
        createdById integer DEFAULT NULL,
        createdWorkstationId integer DEFAULT NULL,
        lastChangedById integer DEFAULT NULL,
        lastChangedWorkstationId integer DEFAULT NULL,
        workstationGroupId integer DEFAULT NULL,
        defaultInvoiceGroupId integer DEFAULT NULL,
        PRIMARY KEY (id)
      );

      CREATE TABLE invoicegroup (
        id integer NOT NULL ,
        createdById integer DEFAULT NULL,
        createdWorkstationId integer DEFAULT NULL,
        lastChangedById integer DEFAULT NULL,
        lastChangedWorkstationId integer DEFAULT NULL,
        PRIMARY KEY (id)
      );

      ALTER TABLE user_account ADD FOREIGN KEY (createdWorkstationId) REFERENCES workstation (id);
      ALTER TABLE user_account ADD FOREIGN KEY (lastChangedWorkstationId) REFERENCES workstation (id);
      ALTER TABLE user_account ADD FOREIGN KEY (lastChangedById) REFERENCES user_account (id);
      ALTER TABLE user_account ADD FOREIGN KEY (createdById) REFERENCES user_account (id);

      ALTER TABLE workstation ADD FOREIGN KEY (createdWorkstationId) REFERENCES workstation (id);
      ALTER TABLE workstation ADD FOREIGN KEY (lastChangedWorkstationId) REFERENCES workstation (id);
      ALTER TABLE workstation ADD FOREIGN KEY (lastChangedById) REFERENCES user_account (id);
      ALTER TABLE workstation ADD FOREIGN KEY (createdById) REFERENCES user_account (id);
      ALTER TABLE workstation ADD FOREIGN KEY (defaultInvoiceGroupId) REFERENCES invoicegroup (id);

      ALTER TABLE invoicegroup ADD FOREIGN KEY (createdWorkstationId) REFERENCES workstation (id);
      ALTER TABLE invoicegroup ADD FOREIGN KEY (lastChangedWorkstationId) REFERENCES workstation (id);
      ALTER TABLE invoicegroup ADD FOREIGN KEY (lastChangedById) REFERENCES user_account (id);
      ALTER TABLE invoicegroup ADD FOREIGN KEY (createdById) REFERENCES user_account (id);
    """;

    WbConnection con = getTestUtil().getConnection();
    TestUtil.executeScript(con, sql);

    try
    {
      TableIdentifier tbl = new TableIdentifier("user_account");
      TableDependency dep = new TableDependency(con, tbl);
      dep.readTreeForChildren();
      assertEquals(false, dep.wasAborted());
      assertNotNull(dep.getRootNode());
    }
    finally
    {
      ConnectionMgr.getInstance().disconnectAll();
    }
  }

  @Test
  public void testCycle2()
    throws Exception
  {
    String sql =
      """
      create table main
      (
         BASE integer not null,
         REGION integer not null,
         MOVEMENTNUM integer not null,
         location integer not null,
         store integer not null,
         purchorg integer not null,
         ordernum integer not null,
         DELIVERYPLACE integer not null,
         ADDRPOOL integer not null,
         num integer
      );

      ALTER TABLE main
         ADD CONSTRAINT PK_main PRIMARY KEY (BASE, REGION, MOVEMENTNUM);

      create table STORE
      (
        BASE integer not null,
        REGION integer not null,
        LOCATION integer not null,
        STORE integer not null,
        constraint pk_store primary key (base, region, location, store)
      );

      create table ORDERS
      (
        BASE integer not null,
        PURCHORG integer not null,
        ORDERNUM integer not null,
        primary key (base, purchorg, ordernum)
      );

      create table REGION
      (
         BASE integer not null,
         REGION integer not null,
         primary key (base,region)
      );

      create table DELIVERYPLACE
      (
        BASE integer not null,
        REGION integer not null,
        LOCATION integer not null,
        STORE integer not null,
        DELIVERYPLACE integer not null,
        primary key (BASE,REGION,LOCATION,STORE,DELIVERYPLACE)
      );

      create table CONTACTPERSON
      (
         BASE integer not null,
         ADDRPOOL integer not null,
         num integer not null,
         primary key (BASE,ADDRPOOL,num)
      );

      ALTER TABLE main
        ADD CONSTRAINT F_main_STORE FOREIGN KEY (BASE, REGION, LOCATION, STORE)
        REFERENCES STORE (BASE,REGION,LOCATION,STORE);

      ALTER TABLE main
        ADD CONSTRAINT F_main_ORDER FOREIGN KEY (BASE, PURCHORG, ORDERNUM)
        REFERENCES ORDERS (BASE,PURCHORG,ORDERNUM);

      ALTER TABLE main
        ADD CONSTRAINT F_main_REGION FOREIGN KEY (BASE, REGION)
        REFERENCES REGION (BASE,REGION);

      ALTER TABLE main
        ADD CONSTRAINT F_main_DELIVERYPLACE FOREIGN KEY (BASE, REGION, LOCATION, STORE, DELIVERYPLACE)
        REFERENCES DELIVERYPLACE (BASE,REGION,LOCATION,STORE,DELIVERYPLACE);

      ALTER TABLE main
        ADD CONSTRAINT F_main_CONTACTPERSON FOREIGN KEY (BASE, ADDRPOOL, num)
        REFERENCES CONTACTPERSON (BASE,ADDRPOOL,num);
      commit;
      """;

    WbConnection con = getTestUtil().getConnection();
    TestUtil.executeScript(con, sql);

    try
    {
      TableIdentifier tbl = new DbObjectFinder(con).findTable(new TableIdentifier("main"));
      TableDependency dep = new TableDependency(con, tbl);
      dep.readTreeForParents();
      assertEquals(false, dep.wasAborted());
      assertNotNull(dep.getRootNode());
      List<DependencyNode> children = dep.getRootNode().getChildren();
      assertEquals(5, children.size());
    }
    finally
    {
      ConnectionMgr.getInstance().disconnectAll();
    }
  }

  @Test
  public void testGetOutgoingFks()
    throws Exception
  {
    WbConnection con = createRegularDB();
    DbObjectFinder finder = new DbObjectFinder(con);
    TableIdentifier tbl = finder.findTable(new TableIdentifier("child2"));

    TableDependency dep = new TableDependency(con);
    dep.setMainTable(tbl);
    List<DependencyNode> fklist = dep.getOutgoingForeignKeys();
    assertNotNull(fklist);
    assertEquals(1, fklist.size());
    assertEquals("BASE", fklist.get(0).getTable().getTableName());

    tbl = finder.findTable(new TableIdentifier("child2_detail"));
    dep.setMainTable(tbl);
    fklist = dep.getOutgoingForeignKeys();
    assertNotNull(fklist);
    assertEquals(1, fklist.size());
    assertEquals("CHILD2", fklist.get(0).getTable().getTableName());
  }
}
