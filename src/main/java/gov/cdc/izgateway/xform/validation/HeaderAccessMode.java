package gov.cdc.izgateway.xform.validation;

/** Which allowlist flag a {@link ValidHeaderPath}-annotated field must satisfy when it addresses a header.<Name> path. */
public enum HeaderAccessMode {
    READABLE,
    WRITABLE
}
