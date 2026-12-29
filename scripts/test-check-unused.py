#!/usr/bin/env python3
"""The unused-code check must find what it is for, and only that."""
import importlib.util
import pathlib
import unittest

spec = importlib.util.spec_from_file_location('unused', pathlib.Path(__file__).with_name('check-unused.py'))
unused = importlib.util.module_from_spec(spec)
spec.loader.exec_module(unused)
MAIN = 'app/src/main/java/A.kt'


class Unused(unittest.TestCase):
    def test_finds_a_screen_nothing_opens(self):
        found = unused.problems({MAIN: '/** Old. */\n@Composable\nfun OldScreen() {}\n'}, {})
        self.assertEqual([f'{MAIN}:3 OldScreen is not used. Remove it.'], found)

    def test_a_caller_in_the_app_is_enough_but_a_comment_or_a_test_is_not(self):
        code = {MAIN: 'fun Screen() {}\n'}
        self.assertEqual([], unused.problems({**code, 'iosApp/App.swift': 'Screen()'}, {}))
        self.assertEqual(1, len(unused.problems({**code, 'iosApp/App.swift': '// Screen()'}, {})))
        self.assertEqual(1, len(unused.problems({**code, 'app/src/androidTest/java/T.kt': 'Screen()'}, {})))

    def test_an_override_is_called_by_its_platform(self):
        self.assertEqual([], unused.problems({MAIN: 'val x = object : Y() { }\n    override fun onOpen() {}\n'}, {}))

    def test_a_listed_name_is_kept_until_the_entry_is_out_of_date(self):
        code = {MAIN: 'fun forTests() {}\n'}
        self.assertEqual([], unused.problems(code, {'forTests': 'why'}))
        self.assertEqual(1, len(unused.problems({MAIN: 'fun forTests() {}\nval y = forTests()\n'}, {'forTests': 'why'})))

    def test_a_listed_name_needs_a_reason(self):
        with self.assertRaises(SystemExit):
            unused.allowed('forTests\n')


if __name__ == '__main__':
    unittest.main()
