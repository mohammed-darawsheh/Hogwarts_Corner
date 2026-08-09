package com.example.hogwartscorner.model;

public class SectionOption {

    private final int sectionId;
    private final String code;
    private final String name;

    public SectionOption(int sectionId, String code, String name) {
        this.sectionId = sectionId;
        this.code = code;
        this.name = name;
    }

    public int getSectionId() {
        return sectionId;
    }

    @Override
    public String toString() {
        return code + " - " + name;
    }
}