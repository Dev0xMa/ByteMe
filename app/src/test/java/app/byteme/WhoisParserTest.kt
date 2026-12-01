package app.byteme

import app.byteme.whois.WhoisField
import app.byteme.whois.WhoisParser
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WhoisParserTest {

    @Test
    fun rdapDomain() {
        val json = JSONObject(
            """
            {"objectClassName":"domain","ldhName":"EXAMPLE.COM",
             "status":["client transfer prohibited"],
             "events":[{"eventAction":"registration","eventDate":"1995-08-14T04:00:00Z"},
                       {"eventAction":"expiration","eventDate":"2026-08-13T04:00:00Z"}],
             "nameservers":[{"ldhName":"A.IANA-SERVERS.NET"},{"ldhName":"B.IANA-SERVERS.NET"}],
             "entities":[{"roles":["registrar"],
               "vcardArray":["vcard",[["version",{},"text","4.0"],["fn",{},"text","RESERVED-IANA"]]]}]}
            """
        )
        val fields = WhoisParser.parseRdap(json, "RDAP").fields.toMap()
        assertEquals("example.com", fields[WhoisField.DOMAIN])
        assertEquals("RESERVED-IANA", fields[WhoisField.REGISTRAR])
        assertEquals("1995-08-14", fields[WhoisField.CREATED])
        assertEquals("2026-08-13", fields[WhoisField.EXPIRES])
        assertEquals("a.iana-servers.net\nb.iana-servers.net", fields[WhoisField.NAME_SERVERS])
    }

    @Test
    fun rdapIpNetwork() {
        val json = JSONObject(
            """
            {"objectClassName":"ip network","handle":"NET-8-8-8-0-2","name":"GOGL",
             "startAddress":"8.8.8.0","endAddress":"8.8.8.255","country":"US",
             "entities":[{"roles":["administrative"],"entities":[]},
                         {"roles":["registrant"],
                          "vcardArray":["vcard",[["fn",{},"text","Google LLC"]]]}]}
            """
        )
        val fields = WhoisParser.parseRdap(json, "RDAP").fields.toMap()
        assertEquals("GOGL", fields[WhoisField.NETWORK])
        assertEquals("8.8.8.0 – 8.8.8.255", fields[WhoisField.RANGE])
        assertEquals("Google LLC", fields[WhoisField.ORGANIZATION])
        assertEquals("US", fields[WhoisField.COUNTRY])
    }

    @Test
    fun textWhois() {
        val raw = """
            % comment
            Domain Name: EXAMPLE.TR
            Registrar: Some Registrar Ltd.
            Creation Date: 2001-02-03T00:00:00Z
            Name Server: NS1.EXAMPLE.TR 1.2.3.4
            Name Server: ns2.example.tr
            Domain Status: clientTransferProhibited https://icann.org/epp
            Domain Status: clientTransferProhibited https://icann.org/epp
        """.trimIndent()
        val fields = WhoisParser.parseText(raw, "whois.example").fields.toMap()
        assertEquals("EXAMPLE.TR", fields[WhoisField.DOMAIN])
        assertEquals("Some Registrar Ltd.", fields[WhoisField.REGISTRAR])
        assertEquals("2001-02-03", fields[WhoisField.CREATED])
        assertEquals("ns1.example.tr\nns2.example.tr", fields[WhoisField.NAME_SERVERS])
        assertEquals("clientTransferProhibited", fields[WhoisField.STATUS])
    }

    @Test
    fun trabisSections() {
        val raw = listOf(
            "** Domain Name: metu.edu.tr", "Domain Status: Active", "Frozen Status: -", "",
            "** Registrant:", "Orta Doğu Teknik Üniversitesi", "Hidden upon user request", "",
            "** Registrar:", "NIC Handle\t\t: tk1036", "Organization Name\t: TRABİS KK", "",
            "** Domain Servers:", "ns1.metu.edu.tr 144.122.144.171", "ns2.metu.edu.tr 144.122.144.170 2001:a98:30:cc::4:ad02", "",
            "** Additional Info:", "Created on..............: 2003-Mar-11.", "Expires on..............: 2027-Mar-10.",
        ).joinToString("\n")
        val fields = WhoisParser.parseText(raw, "whois.trabis.gov.tr").fields.toMap()
        assertEquals("metu.edu.tr", fields[WhoisField.DOMAIN])
        assertEquals("TRABİS KK", fields[WhoisField.REGISTRAR])
        assertEquals("Orta Doğu Teknik Üniversitesi", fields[WhoisField.ORGANIZATION])
        assertEquals("ns1.metu.edu.tr\nns2.metu.edu.tr", fields[WhoisField.NAME_SERVERS])
        assertEquals("2003-03-11", fields[WhoisField.CREATED])
        assertEquals("2027-03-10", fields[WhoisField.EXPIRES])
        assertEquals("Active", fields[WhoisField.STATUS])
    }

    @Test
    fun ianaReferral() {
        assertEquals("whois.verisign-grs.com", WhoisParser.referral("domain: COM\nrefer:        whois.verisign-grs.com\n"))
        assertEquals("whois.ripe.net", WhoisParser.referral("inetnum: 85.0.0.0\nwhois: whois.ripe.net"))
        assertNull(WhoisParser.referral("% no referral here"))
    }
}
