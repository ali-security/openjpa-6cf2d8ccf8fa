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
package org.apache.commons.collections.set;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import junit.framework.TestCase;

/**
 * Verifies that the commons-collections {@link ListOrderedSet} embedded in the
 * aggregate jar rejects an out-of-range index before its backing set is
 * modified, so the set and its order list cannot diverge.
 *
 * @see <a href="https://issues.apache.org/jira/browse/COLLECTIONS-701">COLLECTIONS-701</a>
 */
public class TestListOrderedSetIndexBounds extends TestCase {

    private static final Integer ZERO = new Integer(0);
    private static final Integer ONE = new Integer(1);
    private static final Integer TWO = new Integer(2);

    private Set makeEmptySet() {
        return ListOrderedSet.decorate(new HashSet());
    }

    public void testListAddIndexedOutOfBounds() {
        ListOrderedSet set = (ListOrderedSet) makeEmptySet();
        set.add(ZERO);

        // an out-of-range index is rejected before the backing set is touched
        try {
            set.add(5, ONE);
            fail("Expected IndexOutOfBoundsException");
        } catch (IndexOutOfBoundsException e) {
            // expected
        }
        assertFalse("rejected element leaked into the backing set", set.contains(ONE));
        assertEquals("backing set and order list diverged", set.size(), set.asList().size());
        // the element is still insertable afterwards
        assertTrue(set.add(ONE));
        assertSame(ONE, set.get(1));

        ListOrderedSet other = (ListOrderedSet) makeEmptySet();
        other.add(ZERO);
        try {
            other.addAll(9, Arrays.asList(new Object[] { ONE, TWO }));
            fail("Expected IndexOutOfBoundsException");
        } catch (IndexOutOfBoundsException e) {
            // expected
        }
        assertFalse(other.contains(ONE));
        assertFalse(other.contains(TWO));
        assertEquals("backing set and order list diverged", other.size(), other.asList().size());
    }

}
