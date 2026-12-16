package com.hsb.mkss1.usecases.output;

/** OUTPUT DATA: one line item (plain values, no entity leaves the use case ring). */
public record LineItemOutputData(long id, String name, int unitPriceInCents, int quantity, int totalPriceInCents) { }
