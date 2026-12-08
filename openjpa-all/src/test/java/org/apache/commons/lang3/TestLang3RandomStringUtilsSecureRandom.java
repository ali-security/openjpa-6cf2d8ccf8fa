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
package org.apache.commons.lang3;

import java.lang.reflect.Field;
import java.security.SecureRandom;
import java.util.Random;

import junit.framework.TestCase;

/**
 * Verifies that the commons-lang3 {@link RandomStringUtils} embedded in the
 * aggregate jar draws the strings of its methods that do not take a
 * {@link Random} argument from a cryptographically strong
 * {@link SecureRandom} rather than from a predictable {@link Random}.
 *
 * @see <a href="https://github.com/apache/commons-lang/commit/17c32087ad475b043e373e56f2a489d79046334d">commons-lang 17c32087</a>
 */
public class TestLang3RandomStringUtilsSecureRandom extends TestCase {

    /**
     * Test {@code RandomStringUtils.random} works appropriately when chars specified.
     */
    public void testRandomWithChars() {
        final char[] digitChars = {'0', '1', '2', '3', '4', '5', '6', '7', '8', '9'};

        String r1, r2, r3;

        r1 = RandomStringUtils.random(50, 0, digitChars.length, true, true, digitChars);
        assertEquals("randomNumeric(50)", 50, r1.length());
        for (int i = 0; i < r1.length(); i++) {
            assertTrue("r1 contains numeric",
                    Character.isDigit(r1.charAt(i)) && !Character.isLetter(r1.charAt(i)));
        }
        r2 = RandomStringUtils.randomNumeric(50);
        assertTrue("!r1.equals(r2)", !r1.equals(r2));

        r3 = RandomStringUtils.random(50, 0, digitChars.length, true, true, digitChars);
        assertTrue("!r1.equals(r3)", !r1.equals(r3));
        assertTrue("!r2.equals(r3)", !r2.equals(r3));
    }

    /**
     * Test {@code RandomStringUtils.random} works appropriately when letters=true
     * and the range does not only include ASCII letters.
     * Fails with probability less than 2^-40 (in practice this never happens).
     */
    public void testNonASCIILetters() {
        // Check that the following create a string with 10 characters 0x4e00 (a non-ASCII letter)
        String r1 = RandomStringUtils.random(10, 0x4e00, 0x4e01, true, false);
        assertEquals("wrong length", 10, r1.length());
        for (int i = 0; i < r1.length(); i++) {
            assertEquals("characters not all equal to 0x4e00", (char) 0x4e00, r1.charAt(i));
        }

        // Same with both letters=true and numbers=true
        r1 = RandomStringUtils.random(10, 0x4e00, 0x4e01, true, true);
        assertEquals("wrong length", 10, r1.length());
        for (int i = 0; i < r1.length(); i++) {
            assertEquals("characters not all equal to 0x4e00", (char) 0x4e00, r1.charAt(i));
        }

        // Check that at least one letter is not ASCII
        boolean found = false;
        r1 = RandomStringUtils.random(40, 'F', 0x3000, true, false);
        assertEquals("wrong length", 40, r1.length());
        for (int i = 0; i < r1.length(); i++) {
            assertTrue("characters not all letters", Character.isLetter(r1.charAt(i)));
            if (r1.charAt(i) > 0x7f) {
                found = true;
            }
        }
        assertTrue("no non-ASCII letter generated", found);
    }

    /**
     * Test {@code RandomStringUtils.random} works appropriately when numbers=true
     * and the range does not only include ASCII numbers/digits.
     * Fails with probability less than 2^-40 (in practice this never happens).
     */
    public void testNonASCIINumbers() {
        // Check that the following create a string with 10 characters 0x0660 (a non-ASCII digit)
        String r1 = RandomStringUtils.random(10, 0x0660, 0x0661, false, true);
        assertEquals("wrong length", 10, r1.length());
        for (int i = 0; i < r1.length(); i++) {
            assertEquals("characters not all equal to 0x0660", (char) 0x0660, r1.charAt(i));
        }

        // Same with both letters=true and numbers=true
        r1 = RandomStringUtils.random(10, 0x0660, 0x0661, true, true);
        assertEquals("wrong length", 10, r1.length());
        for (int i = 0; i < r1.length(); i++) {
            assertEquals("characters not all equal to 0x0660", (char) 0x0660, r1.charAt(i));
        }

        // Check that at least one letter is not ASCII
        boolean found = false;
        r1 = RandomStringUtils.random(40, 'F', 0x3000, false, true);
        assertEquals("wrong length", 40, r1.length());
        for (int i = 0; i < r1.length(); i++) {
            assertTrue("characters not all numbers", Character.isDigit(r1.charAt(i)));
            if (r1.charAt(i) > 0x7f) {
                found = true;
            }
        }
        assertTrue("no non-ASCII number generated", found);
    }

    /**
     * Gets the internal static source of randomness used by the methods
     * that do not take a {@link Random} argument.
     */
    private static Random getDefaultRandom() throws Exception {
        Field field = RandomStringUtils.class.getDeclaredField("RANDOM");
        field.setAccessible(true);
        return (Random) field.get(null);
    }

    /**
     * Test that the methods which do not take a {@link Random} argument use a
     * cryptographically strong source of randomness.
     */
    public void testDefaultRandomIsSecureRandom() throws Exception {
        Random random = getDefaultRandom();
        assertNotNull(random);
        assertTrue("internal source of randomness is not a SecureRandom: " + random.getClass().getName(),
                random instanceof SecureRandom);
    }
}
