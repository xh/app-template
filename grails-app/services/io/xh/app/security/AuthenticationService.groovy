package io.xh.app.security

import grails.compiler.GrailsCompileStatic
import grails.gorm.transactions.ReadOnly
import io.xh.hoist.security.BaseAuthenticationService

import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse

import static io.xh.hoist.util.InstanceConfigUtils.getInstanceConfig

/**
 * Implementation of Hoist's {@link BaseAuthenticationService} contract for handling authentication.
 *
 * The template supports only a local password login, for use until the app has a real provider.
 * It is off unless the `usePasswordLogin` instance config is 'true', so that a deployed instance
 * never accepts passwords by accident.
 */
@GrailsCompileStatic
class AuthenticationService extends BaseAuthenticationService  {

    boolean getUsePasswordLogin() {
        getInstanceConfig('usePasswordLogin') == 'true'
    }

    Map getClientConfig() {
        [usePasswordLogin: usePasswordLogin]
    }

    /**
     * Identify the user from the request itself, e.g. by validating an OAuth token sent by the client.
     * Call `setUser()` if successful. Returning true without a user set results in a 401.
     */
    protected boolean completeAuthentication(HttpServletRequest request, HttpServletResponse response) {
        return true
    }

    /** Process an interactive password-driven login. */
    boolean login(HttpServletRequest request, String username, String password) {
        if (!usePasswordLogin) return false

        def user = lookupUser(username, password)
        if (user) {
            setUser(request, user)
            return true
        }
        return false
    }

    /** Example implementation returns true to indicate support for logout (i.e. this is not an SSO app). */
    boolean logout() {
        return true
    }

    @Override
    Map getAdminStats() {
        return [
            *: super.getAdminStats(),
            usePasswordLogin: usePasswordLogin
        ]
    }


    //------------------------
    // Implementation
    //------------------------
    @ReadOnly
    private User lookupUser(String username, String password) {
        def user = User.findByEmailAndEnabled(username, true)
        return user?.checkPassword(password) ? user : null
    }
}
