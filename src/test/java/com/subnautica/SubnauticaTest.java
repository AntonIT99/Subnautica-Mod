package com.subnautica;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SubnauticaTest
{
    @Test
    void idUsesTheModNamespace()
    {
        assertEquals("subnautica:main", Subnautica.id("main").toString());
    }
}
