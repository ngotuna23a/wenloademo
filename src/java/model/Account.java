package model;

import java.io.Serializable;

public final class Account implements Serializable {
    private static final long serialVersionUID = 1L;
    private final int id;
    private final String name;
    private final boolean admin;
    private final boolean localOnly;

    public Account(int id, String name, boolean admin, boolean localOnly) {
        this.id = id;
        this.name = name;
        this.admin = admin;
        this.localOnly = localOnly;
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public boolean isAdmin() { return admin; }
    public boolean isLocalOnly() { return localOnly; }
}
