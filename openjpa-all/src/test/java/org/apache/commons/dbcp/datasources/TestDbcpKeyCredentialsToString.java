/*
 * Licensed to the Apache Software Foundation (ASF) under one
 * or more contributor license agreements.  See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership.  The ASF licenses this file
 * to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License.  You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied.  See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */
package org.apache.commons.dbcp.datasources;

import junit.framework.TestCase;

/**
 * Verifies that the commons-dbcp per-user pool keys embedded in the aggregate
 * jar do not display database credentials in their {@code toString()}
 * output.
 *
 * @see <a href="https://github.com/apache/commons-dbcp/commit/a4c5af0da1de3a7f50c72fc7edaa1f653ca276dd">
 *      commons-dbcp: Do not display credentials in toString()</a>
 */
public class TestDbcpKeyCredentialsToString extends TestCase {

    /**
     * PoolKey.toString() must not display the user name.
     */
    public void testPoolKeyToStringDoesNotDisplayUserName() {
        PoolKey key = new PoolKey("myDataSource", "secretUserName");
        String s = key.toString();
        assertTrue(s, s.indexOf("myDataSource") >= 0);
        assertTrue(s, s.indexOf("secretUserName") < 0);
    }

    public void testPoolKeyEqualsAndHashCodeStillUseUserName() {
        PoolKey key1 = new PoolKey("myDataSource", "user1");
        PoolKey key2 = new PoolKey("myDataSource", "user1");
        PoolKey key3 = new PoolKey("myDataSource", "user2");
        assertEquals(key1, key2);
        assertEquals(key1.hashCode(), key2.hashCode());
        assertFalse(key1.equals(key3));
    }

    /**
     * UserPassKey.toString() must not display the user name or the password.
     */
    public void testUserPassKeyToStringDoesNotDisplayCredentials() {
        UserPassKey key = new UserPassKey("secretUserName", "secretPassword");
        String s = key.toString();
        assertTrue(s, s.indexOf("secretUserName") < 0);
        assertTrue(s, s.indexOf("secretPassword") < 0);
        // The credentials remain available to the pool
        assertEquals("secretUserName", key.getUsername());
        assertEquals("secretPassword", key.getPassword());
    }
}
