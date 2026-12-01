package service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Staff may only log in at the club: which addresses count as "at the club". */
class ClubNetworkTest {

    @Test
    void clubComputersAreAllowed() {
        assertTrue(ClubNetwork.isClubAddress("192.168.1.25"));     // the usual club router
        assertTrue(ClubNetwork.isClubAddress("10.0.0.7"));
        assertTrue(ClubNetwork.isClubAddress("172.20.3.4"));
        assertTrue(ClubNetwork.isClubAddress("localhost"));        // the club server itself
        assertTrue(ClubNetwork.isClubAddress("127.0.0.1"));
        assertTrue(ClubNetwork.isClubAddress("::ffff:192.168.1.30"));
        assertTrue(ClubNetwork.isClubAddress("COUNTER-PC"));       // a computer name on the club network
    }

    @Test
    void homeComputersThroughTailscaleAreNotAtTheClub() {
        assertFalse(ClubNetwork.isClubAddress("100.101.5.7"));
        assertFalse(ClubNetwork.isClubAddress("100.64.0.1"));
        assertFalse(ClubNetwork.isClubAddress("fd7a:115c:a1e0::1234"));
        assertFalse(ClubNetwork.isClubAddress("owner-laptop.tail1234.ts.net"));
    }

    @Test
    void internetAddressesAreNotAtTheClub() {
        assertFalse(ClubNetwork.isClubAddress("49.37.120.5"));
        assertFalse(ClubNetwork.isClubAddress("172.32.0.1"));     // just outside 172.16-31
        assertFalse(ClubNetwork.isClubAddress(""));
        assertFalse(ClubNetwork.isClubAddress(null));
    }
}
