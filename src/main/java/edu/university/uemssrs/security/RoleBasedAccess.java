package edu.university.uemssrs.security;

public final class RoleBasedAccess {

    private RoleBasedAccess() {
        // Prevent instantiation
    }

    public static final String REPORTER = "ROLE_REPORTER";

    public static final String INTAKE_OFFICER = "ROLE_INTAKE_OFFICER";

    public static final String CASE_MANAGER = "ROLE_CASE_MANAGER";

    public static final String INVESTIGATOR = "ROLE_INVESTIGATOR";

    public static final String DECISION_AUTHORITY =
            "ROLE_DECISION_AUTHORITY";

    public static final String SYSTEM_ADMINISTRATOR =
            "ROLE_SYSTEM_ADMINISTRATOR";

    public static final String AUDITOR = "ROLE_AUDITOR";
}