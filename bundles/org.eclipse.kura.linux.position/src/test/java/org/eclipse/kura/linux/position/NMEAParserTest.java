/*******************************************************************************
 * Copyright (c) 2017, 2024 Eurotech and/or its affiliates and others
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 *
 * Contributors:
 *  Eurotech
 ******************************************************************************/
package org.eclipse.kura.linux.position;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.time.LocalDateTime;

import org.eclipse.kura.linux.position.serial.NMEAParser;
import org.eclipse.kura.linux.position.serial.NMEAParser.ParseException;
import org.junit.jupiter.api.Test;

public class NMEAParserTest {

    private static final double EPS = 0.000001;

    @Test
    void undatedTimeDoesNotAcquireThePreviousDaysDate() throws ParseException {
        NMEAParser parser = new NMEAParser();
        assertNull(parser.getDateTime());
        parser.parseSentence(sentence("GPRMC,235959.125,A,3112.000,N,12130.000,E,0,0,211126,,,A"));
        parser.parseSentence(sentence("GPGGA,000000.250,3112.000,N,12130.000,E,1,06,1.0,5,M,0,M,,"));
        assertEquals("000000.250", parser.getTimeNmea());
        assertEquals(LocalDateTime.of(2026, 11, 21, 23, 59, 59, 125_000_000), parser.getDateTime());
        parser.parseSentence(sentence("GPRMC,000001.250,A,3112.000,N,12130.000,E,0,0,221126,,,A"));
        assertEquals(LocalDateTime.of(2026, 11, 22, 0, 0, 1, 250_000_000), parser.getDateTime());
        assertTrue(parser.parseSentence(sentence("GPRMC,000002,A,3112.000,N,12130.000,E,0,0,311126,,,A")));
        assertNull(parser.getDateTime());
    }

    private static String sentence(String body) {
        return "$" + body + String.format("*%02X\n", body.chars().reduce(0, (a, b) -> a ^ b));
    }

    @Test
    public void testConvertPositionlat90S() {
        NMEAParser parser = new NMEAParser();

        double pos = parser.convertPositionlat("900.0000", "S");

        assertTrue(pos >= -90.0, "Bounds are expected to be respected");
        assertEquals(-90.0, pos, EPS, "Expected value within limits");
    }

    @Test
    public void testConvertPositionlat90N() {
        NMEAParser parser = new NMEAParser();

        double pos = parser.convertPositionlat("900.0000", "N");

        assertTrue(pos <= 90.0, "Bounds are expected to be respected");
        assertEquals(90.0, pos, EPS, "Expected value within limits");
    }

    @Test
    public void testConvertPositionlat0N() {
        NMEAParser parser = new NMEAParser();

        double pos = parser.convertPositionlat("0000.0000", "N");

        assertEquals(0.0, pos, EPS, "Expected value within limits");
    }

    @Test
    public void testConvertPositionlat451N() {
        NMEAParser parser = new NMEAParser();

        double pos = parser.convertPositionlat("451.2345", "N");

        assertEquals(45.020575, pos, EPS, "Expected value within limits");
    }

    @Test
    public void testConvertPositionlat4559S() {
        NMEAParser parser = new NMEAParser();

        double pos = parser.convertPositionlat("4559.0123", "S");

        assertEquals(-45.983538, pos, EPS, "Expected value within limits");
    }

    @Test
    public void testConvertPositionlat559S() {
        NMEAParser parser = new NMEAParser();

        double pos = parser.convertPositionlat("0559.0123", "S");

        assertEquals(-5.983538, pos, EPS, "Expected value within limits");
    }

    @Test
    public void testConvertPositionlon180E() {
        NMEAParser parser = new NMEAParser();

        double pos = parser.convertPositionlon("18000.0000", "E");

        assertTrue(pos <= 180.0, "Bounds are expected to be respected");
        assertEquals(180.0, pos, EPS, "Expected value within limits");
    }

    @Test
    public void testConvertPositionlon180W() {
        NMEAParser parser = new NMEAParser();

        double pos = parser.convertPositionlon("18000.0000", "W");

        assertTrue(pos >= -180.0, "Bounds are expected to be respected");
        assertEquals(-180.0, pos, EPS, "Expected value within limits");
    }

    @Test
    public void testConvertPositionlon0() {
        NMEAParser parser = new NMEAParser();

        double pos = parser.convertPositionlon("00000.0000", "W");

        assertEquals(0.0, pos, EPS, "Expected value within limits");
    }

    @Test
    public void testConvertPositionlon1E() {
        NMEAParser parser = new NMEAParser();

        double pos = parser.convertPositionlon("00100.0000", "E");

        assertEquals(1.0, pos, EPS, "Expected value within limits");
    }

    @Test
    public void testConvertPositionlon11E() {
        NMEAParser parser = new NMEAParser();

        double pos = parser.convertPositionlon("01100.0000", "E");

        assertEquals(11.0, pos, EPS, "Expected value within limits");
    }

    @Test
    public void testConvertPositionlon111E() {
        NMEAParser parser = new NMEAParser();

        double pos = parser.convertPositionlon("11100.0000", "E");

        assertEquals(111.0, pos, EPS, "Expected value within limits");
    }

    @Test
    public void testConvertPositionlon111ME() {
        NMEAParser parser = new NMEAParser();

        double pos = parser.convertPositionlon("11101.1000", "E");

        assertEquals(111.018333, pos, EPS, "Expected value within limits");
    }

    @Test
    public void testParseSentenceGGA() throws ParseException {
        NMEAParser parser = new NMEAParser();

        parser.parseSentence("$GPGGA,121041.000,4655.3772,N,01513.6390,E,1,06,1.7,478.3,M,44.7,M,,0000*5d\n");

        assertTrue(parser.isValidPosition());
        assertEquals("121041.000", parser.getTimeNmea());
        assertEquals(15.227317, parser.getLongNmea(), EPS);
        assertEquals(46.922953, parser.getLatNmea(), EPS);
        assertEquals(1, parser.getFixQuality());
        assertEquals(6, parser.getNrSatellites());
        assertEquals(1.7, parser.getDOPNmea(), EPS);
        assertEquals(478.3, parser.getAltNmea(), EPS);
    }

    @Test
    public void testParseSentenceGGAInvPos() throws ParseException {
        NMEAParser parser = new NMEAParser();

        parser.parseSentence("$GPGGA,121041.000,4655.3772,N,01513.6390,E,0,06,1.7,478.3,M,44.7,M,,0000*5c\n");

        assertFalse(parser.isValidPosition());
        assertEquals("121041.000", parser.getTimeNmea());
        assertEquals(15.227317, parser.getLongNmea(), EPS);
        assertEquals(46.922953, parser.getLatNmea(), EPS);
        assertEquals(0, parser.getFixQuality());
        assertEquals(6, parser.getNrSatellites());
        assertEquals(1.7, parser.getDOPNmea(), EPS);
        assertEquals(478.3, parser.getAltNmea(), EPS);
    }

    @Test
    public void testParseSentenceGLL() throws ParseException {
        NMEAParser parser = new NMEAParser();

        parser.parseSentence("$GPGLL,4655.3772,N,01513.6390,E,121041.000,A,*16\n");

        assertTrue(parser.isValidPosition());
        assertEquals("121041.000", parser.getTimeNmea());
        assertEquals(15.227317, parser.getLongNmea(), EPS);
        assertEquals(46.922953, parser.getLatNmea(), EPS);
    }

    @Test
    public void testParseSentenceGSA() throws ParseException {
        NMEAParser parser = new NMEAParser();

        parser.parseSentence("$GPGSA,A,3,25,23,07,27,20,04,,,,,,,4.9,1.7,4.6*39\n");

        assertTrue(parser.isValidPosition());
        assertEquals(3, parser.getFix3DNmea());
        assertEquals(4.9, parser.getPDOPNmea(), EPS);
        assertEquals(1.7, parser.getHDOPNmea(), EPS);
        assertEquals(4.6, parser.getVDOPNmea(), EPS);
    }

    @Test
    public void testParseSentenceGSAInvalidPos() throws ParseException {
        NMEAParser parser = new NMEAParser();

        parser.parseSentence("$GPGSA,A,1,25,23,07,27,20,04,,,,,,,4.9,1.7,4.6*3B\n");

        assertFalse(parser.isValidPosition());
        assertEquals(1, parser.getFix3DNmea());
    }

    @Test
    public void testParseSentenceRMC() throws ParseException {
        NMEAParser parser = new NMEAParser();

        parser.parseSentence("$GPRMC,121041.000,A,4655.3772,N,01513.6390,E,0.31,319.55,220517,,*7\n");

        assertTrue(parser.isValidPosition());
        assertEquals("121041.000", parser.getTimeNmea());
        assertEquals("220517", parser.getDateNmea());
        assertEquals(15.227317, parser.getLongNmea(), EPS);
        assertEquals(46.922953, parser.getLatNmea(), EPS);
        assertEquals(0.159478, parser.getSpeedNmea(), EPS);
        assertEquals(319.55, parser.getTrackNmea(), EPS);
    }

    @Test
    public void testParseSentenceRMCInvalidStatus() throws ParseException {
        NMEAParser parser = new NMEAParser();

        parser.parseSentence("$GPRMC,121041.000,V,4655.3772,N,01513.6390,E,0.31,319.55,220517,,*10\n");

        assertFalse(parser.isValidPosition());
        assertEquals("121041.000", parser.getTimeNmea());
        assertEquals("220517", parser.getDateNmea());
        assertEquals(15.227317, parser.getLongNmea(), EPS);
        assertEquals(46.922953, parser.getLatNmea(), EPS);
        assertEquals(0, parser.getFixQuality());
        assertEquals(0.159478, parser.getSpeedNmea(), EPS);
        assertEquals(319.55, parser.getTrackNmea(), EPS);
    }

    @Test
    public void testParseSentenceVTG() throws ParseException {
        NMEAParser parser = new NMEAParser();

        parser.parseSentence("$GNVTG,,,,,,,12.34,,,,*4a\n");

        assertEquals(12.34 / 3.6, parser.getSpeedNmea(), EPS);
    }

    @Test
    public void testBadChecksum() {
        NMEAParser parser = new NMEAParser();

        try {
            parser.parseSentence("$GNVTG,,,,,,,12.34,,,,*4b\n");
        } catch (ParseException e) {
            assertEquals(NMEAParser.Code.BAD_CHECKSUM, e.getCode());
            return;
        }
        fail("Exception expected");
    }

    @Test
    public void testInvalidSentence() {
        NMEAParser parser = new NMEAParser();

        try {
            parser.parseSentence("$INVALID,,,,,,,12.34,,,,*57\n");
        } catch (ParseException e) {
            assertEquals(NMEAParser.Code.INVALID, e.getCode());
            return;
        }
        fail("Exception expected");
    }

    @Test
    public void testUnrecognizedSentence() {
        NMEAParser parser = new NMEAParser();

        try {
            parser.parseSentence("$GGG,,,,,,,12.34,,,,*41\n");
        } catch (ParseException e) {
            assertEquals(NMEAParser.Code.UNRECOGNIZED, e.getCode());
            return;
        }
        fail("Exception expected");
    }
}
