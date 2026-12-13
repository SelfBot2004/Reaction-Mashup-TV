#!/usr/bin/env python3
import unittest

from verify_reaction_fixture_receipt import passed


class FixtureReceiptTest(unittest.TestCase):
    ESCAPED = (
        "INSTRUMENTATION_RESULT: stream=\\nREACTION_WALL_LOCAL_FIXTURE_PASS\\n\n"
        "INSTRUMENTATION_CODE: -1\n"
    )

    def test_exact_adb_output(self):
        self.assertTrue(passed(self.ESCAPED))
        self.assertTrue(passed(self.ESCAPED.replace("\n", "\r\n")))

    def test_native_multiline_stream(self):
        self.assertTrue(passed(
            "INSTRUMENTATION_RESULT: stream=\n\nREACTION_WALL_LOCAL_FIXTURE_PASS\n\n"
            "INSTRUMENTATION_CODE: -1\n"
        ))

    def test_success_code_alone_is_not_enough(self):
        self.assertFalse(passed("INSTRUMENTATION_CODE: -1\n"))

    def test_marker_requires_correct_final_code(self):
        for code in ["0", "1", "-2", "0\nINSTRUMENTATION_CODE: -1"]:
            with self.subTest(code=code):
                self.assertFalse(passed(self.ESCAPED.replace("-1", code)))
        self.assertFalse(passed("INSTRUMENTATION_CODE: -1\n" + self.ESCAPED))

    def test_exact_marker_in_stream_only(self):
        for token in ["not_REACTION_WALL_LOCAL_FIXTURE_PASS", "REACTION_WALL_LOCAL_FIXTURE_PASS_extra",
                      "REACTION_WALL_LOCAL_FIXTURE_FAILED"]:
            with self.subTest(token=token):
                self.assertFalse(passed(self.ESCAPED.replace("REACTION_WALL_LOCAL_FIXTURE_PASS", token)))
        self.assertFalse(passed("REACTION_WALL_LOCAL_FIXTURE_PASS\nINSTRUMENTATION_CODE: -1\n"))

    def test_duplicate_stream_or_marker_is_not_accepted(self):
        self.assertFalse(passed(self.ESCAPED.replace("INSTRUMENTATION_CODE", self.ESCAPED)))
        self.assertFalse(passed("REACTION_WALL_LOCAL_FIXTURE_PASS\n" + self.ESCAPED))

    def test_failures_override_apparent_pass(self):
        for failure in ["INSTRUMENTATION_ABORTED: test aborted",
                        "INSTRUMENTATION_FAILED: unable to start",
                        "INSTRUMENTATION_RESULT: shortMsg=crash",
                        "INSTRUMENTATION_STATUS: stack=java.lang.AssertionError"]:
            with self.subTest(failure=failure):
                self.assertFalse(passed(failure + "\n" + self.ESCAPED))

    def test_incomplete_response_does_not_pass(self):
        self.assertFalse(passed(self.ESCAPED.splitlines()[0]))
        self.assertFalse(passed(self.ESCAPED + "Unexpected trailing output\n"))


if __name__ == "__main__":
    unittest.main()
