package org.ffp.hbm1201resource.common.item;

import java.util.List;

/** Generated press-family stamps — do not edit by hand. */
public final class LegacyStampData {

    public record Info(String id, String name, StampType type, int durability) {}

    public static final List<Info> ALL = List.of(
        new Info("stamp_stone_flat", "Flat Stamp (Stone)", StampType.FLAT, 32),
        new Info("stamp_stone_plate", "Plate Stamp (Stone)", StampType.PLATE, 32),
        new Info("stamp_stone_wire", "Wire Stamp (Stone)", StampType.WIRE, 32),
        new Info("stamp_stone_circuit", "Circuit Stamp (Stone)", StampType.CIRCUIT, 32),
        new Info("stamp_iron_flat", "Flat Stamp (Iron)", StampType.FLAT, 64),
        new Info("stamp_iron_plate", "Plate Stamp (Iron)", StampType.PLATE, 64),
        new Info("stamp_iron_wire", "Wire Stamp (Iron)", StampType.WIRE, 64),
        new Info("stamp_iron_circuit", "Circuit Stamp (Iron)", StampType.CIRCUIT, 64),
        new Info("stamp_steel_flat", "Flat Stamp (Steel)", StampType.FLAT, 192),
        new Info("stamp_steel_plate", "Plate Stamp (Steel)", StampType.PLATE, 192),
        new Info("stamp_steel_wire", "Wire Stamp (Steel)", StampType.WIRE, 192),
        new Info("stamp_steel_circuit", "Circuit Stamp (Steel)", StampType.CIRCUIT, 192),
        new Info("stamp_titanium_flat", "Flat Stamp (Titanium)", StampType.FLAT, 256),
        new Info("stamp_titanium_plate", "Plate Stamp (Titanium)", StampType.PLATE, 256),
        new Info("stamp_titanium_wire", "Wire Stamp (Titanium)", StampType.WIRE, 256),
        new Info("stamp_titanium_circuit", "Circuit Stamp (Titanium)", StampType.CIRCUIT, 256),
        new Info("stamp_obsidian_flat", "Flat Stamp (Obsidian)", StampType.FLAT, 512),
        new Info("stamp_obsidian_plate", "Plate Stamp (Obsidian)", StampType.PLATE, 512),
        new Info("stamp_obsidian_wire", "Wire Stamp (Obsidian)", StampType.WIRE, 512),
        new Info("stamp_obsidian_circuit", "Circuit Stamp (Obsidian)", StampType.CIRCUIT, 512),
        new Info("stamp_desh_flat", "Flat Stamp (Desh)", StampType.FLAT, 0),
        new Info("stamp_desh_plate", "Plate Stamp (Desh)", StampType.PLATE, 0),
        new Info("stamp_desh_wire", "Wire Stamp (Desh)", StampType.WIRE, 0),
        new Info("stamp_desh_circuit", "Circuit Stamp (Desh)", StampType.CIRCUIT, 0),
        new Info("stamp_357", ".357 Magnum Stamp", StampType.C357, 1000),
        new Info("stamp_44", ".44 Magnum Stamp", StampType.C44, 1000),
        new Info("stamp_9", "Small Caliber Stamp", StampType.C9, 1000),
        new Info("stamp_50", "Large Caliber Stamp", StampType.C50, 1000),
        new Info("stamp_desh_357", ".357 Magnum Stamp (Desh)", StampType.C357, 0),
        new Info("stamp_desh_44", ".44 Magnum Stamp (Desh)", StampType.C44, 0),
        new Info("stamp_desh_9", "Small Caliber Stamp (Desh)", StampType.C9, 0),
        new Info("stamp_desh_50", "Large Caliber Stamp (Desh)", StampType.C50, 0),
        new Info("stamp_book_printing1", "Printing Press Stamp (Part 1)", StampType.PRINTING1, 0),
        new Info("stamp_book_printing2", "Printing Press Stamp (Part 2)", StampType.PRINTING2, 0),
        new Info("stamp_book_printing3", "Printing Press Stamp (Part 3)", StampType.PRINTING3, 0),
        new Info("stamp_book_printing4", "Printing Press Stamp (Part 4)", StampType.PRINTING4, 0),
        new Info("stamp_book_printing5", "Printing Press Stamp (Part 5)", StampType.PRINTING5, 0),
        new Info("stamp_book_printing6", "Printing Press Stamp (Part 6)", StampType.PRINTING6, 0),
        new Info("stamp_book_printing7", "Printing Press Stamp (Part 7)", StampType.PRINTING7, 0),
        new Info("stamp_book_printing8", "Printing Press Stamp (Part 8)", StampType.PRINTING8, 0)
    );

    private LegacyStampData() {}
}
