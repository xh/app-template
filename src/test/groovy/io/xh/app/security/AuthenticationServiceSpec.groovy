package io.xh.app.security

import grails.testing.gorm.DataTest
import grails.testing.services.ServiceUnitTest
import io.xh.hoist.test.HoistUnitTest
import org.springframework.mock.web.MockHttpServletRequest
import spock.lang.Specification

/** Tests that {@link AuthenticationService} accepts passwords only when told to. */
class AuthenticationServiceSpec extends Specification
    implements ServiceUnitTest<AuthenticationService>, DataTest, HoistUnitTest {

    Class[] getDomainClassesToMock() { [User] }

    def setup() {
        new User(email: 'alice@example.com', name: 'Alice', password: 'pw').save(flush: true, failOnError: true)
    }

    def 'password login is off by default, even with a valid password'() {
        expect:
        !service.usePasswordLogin
        !service.clientConfig.usePasswordLogin
        !service.login(new MockHttpServletRequest(), 'alice@example.com', 'pw')
    }

    def 'password login checks the password when on'() {
        given:
        def enabled = Spy(service) {
            getUsePasswordLogin() >> true
        }

        expect:
        enabled.login(new MockHttpServletRequest(), 'alice@example.com', 'pw')
        !enabled.login(new MockHttpServletRequest(), 'alice@example.com', 'wrong')
    }
}
