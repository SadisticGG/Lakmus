package kz.lakmus.app.analysis

import org.junit.Assert.assertEquals
import org.junit.Test

class LinkCheckerTest {
    private fun danger(text: String) = LinkChecker.checkAll(text).maxOf { it.danger }

    @Test fun officialDomainIsSafe() = assertEquals(0, danger("Откройте https://kaspi.kz/shop"))
    @Test fun subdomainOfOfficialIsSafe() = assertEquals(0, danger("Справка готова: egov.kz"))
    @Test fun brandLookalikeIsDangerous() = assertEquals(3, danger("Подтвердите данные: kaspi-security-check.top/login"))
    @Test fun ipAddressIsDangerous() = assertEquals(3, danger("Оплата: http://192.168.14.7/pay"))
    @Test fun punycodeIsDangerous() = assertEquals(3, danger("Вход: https://xn--80ak6aa92e.com"))
    @Test fun shortenerIsSuspicious() = assertEquals(2, danger("Выплата: bit.ly/vyplata-kz"))
    @Test fun riskyTldIsSuspicious() = assertEquals(2, danger("Подробнее на shop-sale.xyz"))
    @Test fun plainHttpIsLowRisk() = assertEquals(1, danger("Расписание: http://example.com/table"))
}
