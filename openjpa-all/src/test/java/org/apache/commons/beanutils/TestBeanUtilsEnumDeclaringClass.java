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
package org.apache.commons.beanutils;

import java.beans.PropertyDescriptor;

import junit.framework.TestCase;

/**
 * Verifies that the commons-beanutils classes embedded in the aggregate jar do
 * not expose the {@code declaringClass} property of a Java enum, so the
 * enum's {@code ClassLoader} cannot be reached through property expressions
 * such as {@code value.declaringClass.classLoader}.
 *
 * @see <a href="https://nvd.nist.gov/vuln/detail/CVE-2025-48734">CVE-2025-48734</a>
 */
public class TestBeanUtilsEnumDeclaringClass extends TestCase {

    /** A real Java enum; it exposes getDeclaringClass() via java.lang.Enum. */
    public enum Color {
        RED, GREEN
    }

    /** A bean that exposes an enum-typed property. */
    public static class Fixture {
        private Color value = Color.RED;
        private String name = "fixture";

        public Color getValue() {
            return value;
        }

        public void setValue(Color value) {
            this.value = value;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }
    }

    public void testDeclaringClassSuppressedByDefault() throws Exception {
        try {
            new PropertyUtilsBean().getSimpleProperty(Color.RED, "declaringClass");
            fail("Access to 'declaringClass' should have been blocked by default");
        } catch (NoSuchMethodException ex) {
            // expected
        }
    }

    public void testNestedDeclaringClassClassLoaderSuppressedByDefault() throws Exception {
        try {
            new BeanUtilsBean().getProperty(new Fixture(), "value.declaringClass.classLoader");
            fail("Nested access via 'declaringClass.classLoader' should have been blocked");
        } catch (NoSuchMethodException ex) {
            // expected
        }
    }

    public void testDeclaringClassSuppressedViaBeanUtils() throws Exception {
        try {
            new BeanUtilsBean().getProperty(new Fixture(), "value.declaringClass");
            fail("Access to 'declaringClass' should have been blocked by default");
        } catch (NoSuchMethodException ex) {
            // expected
        }
    }

    public void testDeclaringClassSuppressedViaNestedProperty() throws Exception {
        try {
            new PropertyUtilsBean().getNestedProperty(new Fixture(), "value.declaringClass");
            fail("Access to 'declaringClass' should have been blocked by default");
        } catch (NoSuchMethodException ex) {
            // expected
        }
    }

    public void testEnumDescriptorsExcludeDeclaringClass() throws Exception {
        PropertyDescriptor[] descriptors =
            new PropertyUtilsBean().getPropertyDescriptors(Color.class);
        for (int i = 0; i < descriptors.length; i++) {
            assertFalse("declaringClass descriptor must be filtered",
                "declaringClass".equals(descriptors[i].getName()));
            assertFalse("class descriptor must be filtered",
                "class".equals(descriptors[i].getName()));
        }
    }

    public void testOrdinaryPropertiesStillAccessible() throws Exception {
        Fixture fixture = new Fixture();
        assertEquals("fixture", new BeanUtilsBean().getProperty(fixture, "name"));
        assertEquals(Color.RED, new PropertyUtilsBean().getProperty(fixture, "value"));
        new PropertyUtilsBean().setProperty(fixture, "value", Color.GREEN);
        assertEquals(Color.GREEN, fixture.getValue());
    }
}
