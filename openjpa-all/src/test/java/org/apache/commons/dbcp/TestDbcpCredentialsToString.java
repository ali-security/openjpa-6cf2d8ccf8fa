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
package org.apache.commons.dbcp;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.Driver;
import java.util.Properties;

import junit.framework.TestCase;

import org.apache.commons.pool.impl.GenericObjectPool;

/**
 * Verifies that the commons-dbcp classes embedded in the aggregate jar do not
 * display database credentials (user name or password) in their
 * {@code toString()} output, which commonly ends up in logs and exception
 * messages.
 *
 * @see <a href="https://github.com/apache/commons-dbcp/commit/a4c5af0da1de3a7f50c72fc7edaa1f653ca276dd">
 *      commons-dbcp: Do not display credentials in toString()</a>
 */
public class TestDbcpCredentialsToString extends TestCase {

    private static final String URL = "jdbc:apache:commons:testdriver";
    private static final String DRIVER_NAME = "FakeDbcpTestDriver";
    private static final String USER = "secretUserName";
    private static final String PASSWORD = "secretPassword";

    /**
     * toString() must not display the user name reported by the driver's
     * metadata.
     */
    public void testDelegatingConnectionToStringDoesNotDisplayUserName()
        throws Exception {
        DelegatingConnection dc = new DelegatingConnection(
            createConnection(USER));
        assertNoUserName(dc.toString());
    }

    /**
     * Wrapping connections (nested delegates and the pool's own connection
     * class) inherit the credential-free toString() of the innermost
     * delegate.
     */
    public void testWrappedConnectionToStringDoesNotDisplayUserName()
        throws Exception {
        Connection fake = createConnection(USER);
        assertNoUserName(new DelegatingConnection(
            new DelegatingConnection(fake)).toString());
        assertNoUserName(new PoolableConnection(fake, null).toString());
    }

    /**
     * A connection handed out by a dbcp pool must not display the user name
     * in its toString().
     */
    public void testPooledConnectionToStringDoesNotDisplayUserName()
        throws Exception {
        Properties props = new Properties();
        props.setProperty("user", USER);
        props.setProperty("password", PASSWORD);
        RecordingDriver driver = new RecordingDriver();
        GenericObjectPool pool = new GenericObjectPool();
        new PoolableConnectionFactory(new DriverConnectionFactory(
            createDriver(driver), URL, props), pool, null, null, false, true);
        PoolingDataSource ds = new PoolingDataSource(pool);
        try {
            Connection conn = ds.getConnection();
            assertNotNull(conn);
            String s = conn.toString();
            assertNoUserName(s);
            assertTrue(s, s.indexOf(PASSWORD) < 0);
            conn.close();
        } finally {
            pool.close();
        }
    }

    /**
     * toString() must not display the "user" or "password" connection
     * properties.
     */
    public void testDriverConnectionFactoryToStringDoesNotDisplayCredentials() {
        Properties props = new Properties();
        props.setProperty("user", USER);
        props.setProperty("password", PASSWORD);
        props.setProperty("otherProperty", "otherValue");
        DriverConnectionFactory factory = new DriverConnectionFactory(
            createDriver(new RecordingDriver()), URL, props);

        String s = factory.toString();
        assertTrue(s, s.indexOf(URL) >= 0);
        assertTrue(s, s.indexOf("otherProperty=otherValue") >= 0);
        assertTrue(s, s.indexOf(USER) < 0);
        assertTrue(s, s.indexOf(PASSWORD) < 0);
    }

    /**
     * The factory's own properties are left untouched by toString() and are
     * still used to connect.
     */
    public void testDriverConnectionFactoryStillConnectsWithCredentials()
        throws Exception {
        Properties props = new Properties();
        props.setProperty("user", USER);
        props.setProperty("password", PASSWORD);
        RecordingDriver driver = new RecordingDriver();
        DriverConnectionFactory factory = new DriverConnectionFactory(
            createDriver(driver), URL, props);

        factory.toString();
        assertEquals(USER, props.getProperty("user"));
        assertEquals(PASSWORD, props.getProperty("password"));

        Connection conn = factory.createConnection();
        assertNotNull(conn);
        assertEquals(URL, driver.url);
        assertSame(props, driver.info);
        assertEquals(USER, driver.info.getProperty("user"));
        assertEquals(PASSWORD, driver.info.getProperty("password"));
        conn.close();
    }

    public void testDriverConnectionFactoryToStringNullProperties() {
        DriverConnectionFactory factory = new DriverConnectionFactory(
            createDriver(new RecordingDriver()), URL, null);
        String s = factory.toString();
        assertTrue(s, s.endsWith(";" + URL + ";null]"));
    }

    private static void assertNoUserName(String s) {
        assertTrue(s, s.indexOf(URL) >= 0);
        assertTrue(s, s.indexOf(DRIVER_NAME) >= 0);
        assertTrue(s, s.indexOf(USER) < 0);
        assertTrue(s, s.indexOf("UserName") < 0);
    }

    /**
     * Creates a fake open connection whose metadata reports the given user
     * name.
     */
    private static Connection createConnection(final String userName) {
        final DatabaseMetaData meta = (DatabaseMetaData) newProxy(
            DatabaseMetaData.class, new InvocationHandler() {
                public Object invoke(Object proxy, Method method,
                    Object[] args) {
                    String name = method.getName();
                    if ("getURL".equals(name)) {
                        return URL;
                    }
                    if ("getUserName".equals(name)) {
                        return userName;
                    }
                    if ("getDriverName".equals(name)) {
                        return DRIVER_NAME;
                    }
                    return handleObjectMethod(proxy, method, args);
                }
            });
        return (Connection) newProxy(Connection.class,
            new InvocationHandler() {
                private boolean closed;

                public Object invoke(Object proxy, Method method,
                    Object[] args) {
                    String name = method.getName();
                    if ("getMetaData".equals(name)) {
                        return meta;
                    }
                    if ("isClosed".equals(name)) {
                        return Boolean.valueOf(closed);
                    }
                    if ("close".equals(name)) {
                        closed = true;
                        return null;
                    }
                    return handleObjectMethod(proxy, method, args);
                }
            });
    }

    /**
     * Creates a fake driver which records the arguments it is asked to
     * connect with.
     */
    private static Driver createDriver(final RecordingDriver recorder) {
        return (Driver) newProxy(Driver.class, new InvocationHandler() {
            public Object invoke(Object proxy, Method method, Object[] args) {
                String name = method.getName();
                if ("connect".equals(name)) {
                    recorder.url = (String) args[0];
                    recorder.info = (Properties) args[1];
                    Properties info = recorder.info;
                    return createConnection(info == null ? null
                        : info.getProperty("user"));
                }
                if ("acceptsURL".equals(name)) {
                    return Boolean.TRUE;
                }
                if ("toString".equals(name)) {
                    return DRIVER_NAME;
                }
                return handleObjectMethod(proxy, method, args);
            }
        });
    }

    private static Object newProxy(Class<?> type, InvocationHandler handler) {
        return Proxy.newProxyInstance(
            TestDbcpCredentialsToString.class.getClassLoader(),
            new Class<?>[] { type }, handler);
    }

    private static Object handleObjectMethod(Object proxy, Method method,
        Object[] args) {
        String name = method.getName();
        if ("equals".equals(name)) {
            return Boolean.valueOf(proxy == args[0]);
        }
        if ("hashCode".equals(name)) {
            return Integer.valueOf(System.identityHashCode(proxy));
        }
        if ("toString".equals(name)) {
            return "Fake" + proxy.getClass().getInterfaces()[0].getName();
        }
        return defaultValue(method.getReturnType());
    }

    private static Object defaultValue(Class<?> type) {
        if (type == Boolean.TYPE) {
            return Boolean.FALSE;
        }
        if (type == Integer.TYPE) {
            return Integer.valueOf(0);
        }
        if (type == Long.TYPE) {
            return Long.valueOf(0L);
        }
        if (type == Short.TYPE) {
            return Short.valueOf((short) 0);
        }
        if (type == Byte.TYPE) {
            return Byte.valueOf((byte) 0);
        }
        if (type == Character.TYPE) {
            return Character.valueOf((char) 0);
        }
        if (type == Float.TYPE) {
            return Float.valueOf(0f);
        }
        if (type == Double.TYPE) {
            return Double.valueOf(0d);
        }
        return null;
    }

    /**
     * Records the arguments passed to {@link Driver#connect}.
     */
    private static class RecordingDriver {
        String url;
        Properties info;
    }
}
