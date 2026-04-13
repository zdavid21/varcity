package varcity.dev.features;

public enum Category {
    COMBAT("Combat"),
    MOVEMENT("Movement"),
    RENDER("Render"),
    MISC("Misc"),
    CLIENT("Client");

    public String name = "";

    Category(final String name) {
        this.name = name;
    }
}
