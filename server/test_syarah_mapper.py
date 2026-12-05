#!/usr/bin/env python3
"""Small regression tests for the syarah mapper's title/number rules."""

import unittest

from syarah_mapper import normalize, parse_ordinal, run_overlap, series_ordinal


class OrdinalTest(unittest.TestCase):
    def test_digits(self):
        self.assertEqual(parse_ordinal("KE-8 AL-ARBAIN"), 8)
        self.assertEqual(parse_ordinal("KE-35 AL-ARBA'IN"), 35)
        self.assertEqual(parse_ordinal("31"), 31)

    def test_indonesian_words(self):
        self.assertEqual(parse_ordinal("PERTAMA"), 1)
        self.assertEqual(parse_ordinal("KETIGA PULUH SATU"), 31)
        self.assertEqual(parse_ordinal("KEDUA BELAS"), 12)
        self.assertEqual(parse_ordinal("KESEBELAS"), 11)


class SeriesTest(unittest.TestCase):
    def test_series_number(self):
        self.assertEqual(
            series_ordinal("HADIS KE-35 AL-ARBA'IN: HAK-HAK PERSAUDARAAN"), 
            ("forty_bnawawi40", 35),
        )
        self.assertEqual(
            series_ordinal("HADIS KE-1 AL-ARBAIN: NIAT DALAM BERAMAL"),
            ("forty_bnawawi40", 1),
        )

    def test_other_series_ignored(self):
        self.assertIsNone(
            series_ordinal("HADIS KETIGA PULUH SATU: AL-QUR'AN ADALAH PEMBELA")
        )
        self.assertIsNone(
            series_ordinal("HADIS 8 | KEHORMATAN DARAH | SYARAH ARBAIN NAWAWI")
        )

    def test_qudsi_series(self):
        self.assertEqual(
            series_ordinal("HADIS KE-1 AL-ARBAIN AL-QUDSI: ..."),
            ("forty_bqudsi40", 1),
        )


class TextTest(unittest.TestCase):
    def test_normalize_removes_harakat(self):
        self.assertEqual(normalize("إِنَّمَا الْأَعْمَالُ"), "انما الاعمال")

    def test_run_overlap(self):
        hadith = set("انما الاعمال بالنيات وانما لكل امري ما نوي".split())
        run = set("انما الاعمال بالنيات".split())
        f1, shared, contained, coverage = run_overlap(run, hadith)
        self.assertEqual(shared, 3)
        self.assertEqual(contained, 1.0)
        self.assertAlmostEqual(coverage, 3 / 8)
        self.assertGreater(f1, 0)


if __name__ == "__main__":
    unittest.main()
