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
package org.apache.commons.collections.list;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.ListIterator;

import junit.framework.TestCase;

/**
 * Verifies that the commons-collections {@link SetUniqueList} embedded in the
 * aggregate jar can hold itself without recursing until the stack overflows,
 * and that a rejected index leaves the list and its uniqueness set in sync.
 *
 * @see <a href="https://issues.apache.org/jira/browse/COLLECTIONS-701">COLLECTIONS-701</a>
 */
public class TestSetUniqueListSelfAdd extends TestCase {

    public void testIntCollectionAddAllOutOfBoundsIndex() {
        final SetUniqueList list = new SetUniqueList(new ArrayList(), new HashSet());
        list.add(new Integer(1));
        final Integer newElement = new Integer(2);

        // an out-of-range index must be rejected before the uniqueness set is mutated
        try {
            list.add(5, newElement);
            fail("Expected IndexOutOfBoundsException");
        } catch (IndexOutOfBoundsException e) {
            // expected
        }
        assertFalse("rejected element leaked into the uniqueness set", list.contains(newElement));
        assertEquals("list and uniqueness set diverged", list.size(), list.asSet().size());
        // otherwise the element is silently dropped on the next add
        assertTrue(list.add(newElement));
        assertEquals(newElement, list.get(1));

        try {
            list.addAll(9, Arrays.asList(new Integer[] { new Integer(3), new Integer(4) }));
            fail("Expected IndexOutOfBoundsException");
        } catch (IndexOutOfBoundsException e) {
            // expected
        }
        assertFalse(list.contains(new Integer(3)));
        assertFalse(list.contains(new Integer(4)));
        assertEquals("list and uniqueness set diverged", list.size(), list.asSet().size());
    }

    public void testCollections701() {
        final SetUniqueList uniqueList = new SetUniqueList(new ArrayList(), new HashSet());
        final Integer obj1 = new Integer(1);
        final Integer obj2 = new Integer(2);
        uniqueList.add(obj1);
        uniqueList.add(obj2);
        assertEquals(2, uniqueList.size());
        uniqueList.add(uniqueList);
        assertEquals(3, uniqueList.size());
        final List list = new LinkedList();
        final SetUniqueList decoratedList = SetUniqueList.decorate(list);
        final String s1 = "Apple";
        final String s2 = "Lemon";
        final String s3 = "Orange";
        final String s4 = "Strawberry";
        decoratedList.add(s1);
        decoratedList.add(s2);
        decoratedList.add(s3);
        assertEquals(3, decoratedList.size());
        decoratedList.set(1, s4);
        assertEquals(3, decoratedList.size());
        decoratedList.add(decoratedList);
        assertEquals(4, decoratedList.size());
    }

    public void testCollections701AddSelfToEmptyList() {
        final List source = new ArrayList();
        final List list = SetUniqueList.decorate(source);
        list.add(list);
        assertEquals(1, list.size());
        assertSame(list, list.get(0));
    }

    public void testCollections701AddSelfByIndex() {
        final SetUniqueList uniqueList = SetUniqueList.decorate(new ArrayList());
        uniqueList.add(new Integer(1));
        uniqueList.add(0, uniqueList);
        assertEquals(2, uniqueList.size());
        assertSame(uniqueList, uniqueList.get(0));
        assertEquals(new Integer(1), uniqueList.get(1));
    }

    public void testCollections701AddAllSelf() {
        final SetUniqueList uniqueList = SetUniqueList.decorate(new ArrayList());
        uniqueList.add(new Integer(1));
        uniqueList.addAll(Arrays.asList(new Object[] { uniqueList, new Integer(2) }));
        assertEquals(3, uniqueList.size());
        assertSame(uniqueList, uniqueList.get(1));
        assertEquals(new Integer(2), uniqueList.get(2));
    }

    public void testCollections701ListIteratorAddSelf() {
        final SetUniqueList uniqueList = SetUniqueList.decorate(new ArrayList());
        uniqueList.add(new Integer(1));
        final ListIterator it = uniqueList.listIterator();
        it.next();
        it.add(uniqueList);
        assertEquals(2, uniqueList.size());
        assertSame(uniqueList, uniqueList.get(1));
    }

    public void testCollections701DecorateSelfContainingList() {
        final List source = new ArrayList();
        source.add(new Integer(1));
        source.add(source);
        final SetUniqueList uniqueList = SetUniqueList.decorate(source);
        assertEquals(2, uniqueList.size());
        assertEquals(new Integer(1), uniqueList.get(0));
        assertSame(source, uniqueList.get(1));
    }

}
