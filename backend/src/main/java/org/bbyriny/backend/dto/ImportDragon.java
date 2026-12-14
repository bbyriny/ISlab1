package org.bbyriny.backend.dto;

import org.bbyriny.backend.entity.Color;
import org.bbyriny.backend.entity.DragonCharacter;

import java.time.LocalDate;

public record ImportDragon(
        String name,
        Coords coordinates,
        Cave cave,
        Killer killer,
        Long age,
        String description,
        Color color,
        DragonCharacter character,
        Head head
) {
    public record Coords(long x, Integer y) {}

    public record Cave(Double depth) {}

    public record Head(long size) {}

    public record Killer(String name, Color eyeColor, Color hairColor, LocalDate birthday,
                         Long weight, String passportID, Place location) {}

    public record Place(double x, Double y, double z, String name) {}
}
