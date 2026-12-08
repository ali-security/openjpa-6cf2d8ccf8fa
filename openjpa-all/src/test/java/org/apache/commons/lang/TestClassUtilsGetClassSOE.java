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
package org.apache.commons.lang;

import java.util.Map;

import junit.framework.TestCase;

/**
 * Verifies that {@link ClassUtils#getClass(ClassLoader, String, boolean)} of the
 * commons-lang 2.x embedded in the aggregate jar resolves very long dotted class
 * names without one recursive call per '.', so that a crafted class name raises
 * {@link ClassNotFoundException} instead of a {@link StackOverflowError}.
 *
 * @see <a href="https://nvd.nist.gov/vuln/detail/CVE-2025-48924">CVE-2025-48924</a>
 * @see <a href="https://github.com/apache/commons-lang/commit/904afa78cc58e2897f47eeac0781c3ba6f95b5e6">commons-lang 904afa78</a>
 */
public class TestClassUtilsGetClassSOE extends TestCase {

    public void testGetClassSOE() {
        int numLevels = 9000;
        StringBuffer sb = new StringBuffer(numLevels * 2 + 1);
        sb.append("a");
        for (int i = 0; i < numLevels; i++) {
            sb.append(".a");
        }
        try {
            ClassUtils.getClass(sb.toString());
            fail("Expected ClassNotFoundException");
        } catch (ClassNotFoundException ignore) {
            // ignore
        }
    }

    public void testGetClassLongNameDoesNotOverflowStack() throws Exception {
        // Each '.' used to cost one recursive getClass() call; run on a small stack so
        // a recursive implementation fails with StackOverflowError instead of ClassNotFoundException.
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 5000; i++) {
            sb.append("a.");
        }
        sb.append("b");
        GetClassRunner runner = new GetClassRunner(sb.toString());
        Thread thread = new Thread(null, runner, "TestClassUtilsGetClassSOE-getClass", 256 * 1024);
        thread.start();
        thread.join();
        assertNull("Unexpected error: " + runner.error, runner.error);
        assertTrue("ClassNotFoundException expected", runner.classNotFound);
    }

    public void testGetClassNameLongerThanMaximumLength() throws Exception {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 65536; i++) {
            sb.append('a');
        }
        try {
            ClassUtils.getClass(sb.toString());
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }

    public void testGetClassTooManyArrayDimensions() throws Exception {
        StringBuilder brackets = new StringBuilder("java.lang.String");
        StringBuilder prefix = new StringBuilder();
        for (int i = 0; i < 256; i++) {
            brackets.append("[]");
            prefix.append('[');
        }
        try {
            ClassUtils.getClass(brackets.toString());
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            // expected
        }
        try {
            ClassUtils.getClass(prefix.append("Ljava.lang.String;").toString());
            fail("Expected IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }

    public void testGetClassStillResolvesNames() throws Exception {
        assertEquals(int.class, ClassUtils.getClass("int"));
        assertEquals(String.class, ClassUtils.getClass("java.lang.String"));
        assertEquals(String[].class, ClassUtils.getClass("java.lang.String[]"));
        assertEquals(String[].class, ClassUtils.getClass("[Ljava.lang.String;"));
        assertEquals(int[][].class, ClassUtils.getClass("int[][]"));
        // '.' as inner class separator is still resolved, now iteratively
        assertEquals(Map.Entry.class, ClassUtils.getClass("java.util.Map.Entry"));
        try {
            ClassUtils.getClass("hello..world");
            fail("Expected ClassNotFoundException");
        } catch (ClassNotFoundException expected) {
            // expected
        }
    }

    private static class GetClassRunner implements Runnable {
        private final String className;
        volatile Throwable error;
        volatile boolean classNotFound;

        GetClassRunner(String className) {
            this.className = className;
        }

        public void run() {
            try {
                ClassUtils.getClass(className);
            } catch (ClassNotFoundException e) {
                classNotFound = true;
            } catch (Throwable t) {
                error = t;
            }
        }
    }
}
