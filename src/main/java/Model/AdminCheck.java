package Model;

/**
 * Asked before every operation of the Question Manager, so a question can be viewed or
 * changed only while the administrator is logged in (SRS FR-A-01, FR-A-12, QUAL-03).
 * {@link AdminAuth} is the real check; tests can pass a check that always allows.
 */
@FunctionalInterface
public interface AdminCheck {

    /**
     * @throws AdminAccessException if no administrator is logged in
     */
    void requireAdmin() throws AdminAccessException;
}
