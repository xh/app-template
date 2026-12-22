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

    def 'passwords are stored encrypted and checked, never for users without one'() {
        expect:
        service.find('alice@example.com').password != 'pw'
        service.find('alice@example.com').checkPassword('pw')
        !service.find('alice@example.com').checkPassword('wrong')
        !service.find('bob@example.com').checkPassword('')
    }
}
