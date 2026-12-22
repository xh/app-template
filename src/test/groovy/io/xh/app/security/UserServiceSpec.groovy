package io.xh.app.security

import grails.testing.gorm.DataTest
import grails.testing.services.ServiceUnitTest
import io.xh.hoist.test.HoistUnitTest
import spock.lang.Specification

/** Tests {@link UserService} against an in-memory {@link User} table. */
class UserServiceSpec extends Specification implements ServiceUnitTest<UserService>, DataTest, HoistUnitTest {

    Class[] getDomainClassesToMock() { [User] }

    def setup() {
        new User(email: 'alice@example.com', name: 'Alice', password: 'pw').save(flush: true, failOnError: true)
        new User(email: 'bob@example.com', name: 'Bob', enabled: false).save(flush: true, failOnError: true)
    }

    def 'users are keyed by email and listed with or without disabled accounts'() {
        expect:
        service.find('alice@example.com').name == 'Alice'
        service.find('nobody@example.com') == null
        service.list(false)*.email.toSet() == ['alice@example.com', 'bob@example.com'] as Set
        service.list(true)*.email == ['alice@example.com']
    }

    def 'a first login from an ID token creates the user'() {
        when:
        def user = service.getOrCreateFromTokenResult(
            new TokenValidationResult(email: 'carol@example.com', name: 'Carol', picture: 'http://pic')
        )

        then:
        user.id != null
        user.username == 'carol@example.com'
        user.profilePicUrl == 'http://pic'
        User.count() == 3
    }

    def 'a returning user is updated from the token'() {
        when:
        def user = service.getOrCreateFromTokenResult(
            new TokenValidationResult(email: 'alice@example.com', name: 'Alice Smith')
        )

        then:
        user.name == 'Alice Smith'
        User.count() == 2
    }

    def 'passwords are stored encrypted and checked, never for OAuth-only users'() {
        expect:
        service.find('alice@example.com').password != 'pw'
        service.find('alice@example.com').checkPassword('pw')
        !service.find('alice@example.com').checkPassword('wrong')
        !service.find('bob@example.com').checkPassword('')
    }
}
