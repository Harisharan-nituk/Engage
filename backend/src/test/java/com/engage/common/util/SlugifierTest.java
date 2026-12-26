package com.engage.common.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SlugifierTest {

    @Test
    void slugifiesOrganizationNames() {
        assertEquals("shopping-company", Slugifier.slugify("Shopping Company"));
        assertEquals("organization", Slugifier.slugify("@@@"));
    }
}
