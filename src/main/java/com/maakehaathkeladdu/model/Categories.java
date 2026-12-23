package com.maakehaathkeladdu.model;

import java.util.List;

public final class Categories {
    public static final String DESI_GHEE = "Desi Ghee Laddu";
    public static final String GOND = "Gond ka Laddu";
    public static final String METHI = "Methi ka Laddu";
    public static final String COMBOS = "Family Combos";
    public static final List<String> ALL = List.of(DESI_GHEE, GOND, METHI, COMBOS);

    private Categories() {}
}
