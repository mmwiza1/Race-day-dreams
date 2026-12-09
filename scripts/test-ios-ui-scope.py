#!/usr/bin/env python3
"""N23-25: the draft-PR iOS UI scope decision on short and very long changed-file lists."""
import pathlib
import subprocess
import unittest

SCRIPT = pathlib.Path(__file__).resolve().with_name("ios-ui-scope.sh")


def scope(paths):
    result = subprocess.run(
        ["bash", "-o", "pipefail", str(SCRIPT)],
        input="\n".join(paths) + "\n",
        capture_output=True,
        text=True,
        check=True,
    )
    return result.stdout.strip()


class IosUiScopeTest(unittest.TestCase):
    def test_native_ios_paths_need_the_suite(self):
        for path in [
            "iosApp/RaceDayDreams.swift",
            "sharedUi/src/iosMain/kotlin/A.kt",
            "sharedUi/src/iosTest/kotlin/A.kt",
            "sharedStorage/src/appleMain/kotlin/A.kt",
            "sharedHealth/src/nativeMain/kotlin/A.kt",
            ".github/workflows/multiplatform.yml",
            "scripts/check-ios-startup.swift",
            "scripts/ios-ui-scope.sh",
        ]:
            self.assertEqual("true", scope(["README.md", path]), path)

    def test_other_paths_do_not(self):
        self.assertEqual(
            "false",
            scope(["app/src/main/A.kt", "docs/x.md", "sharedUi/src/commonMain/A.kt"]),
        )

    def test_a_long_list_with_an_early_match_is_not_lost_to_a_broken_pipe(self):
        # The regression: a match near the start of a list far larger than a pipe buffer.
        long = ["iosApp/A.swift"] + [
            f"docs/screenshots/canonical/screen-{i:05}.png" for i in range(20_000)
        ]
        self.assertEqual("true", scope(long))

    def test_a_long_list_with_a_late_match_or_none(self):
        filler = [f"app/src/test/resources/f{i:05}.json" for i in range(20_000)]
        self.assertEqual("true", scope(filler + ["sharedUi/src/iosMain/kotlin/A.kt"]))
        self.assertEqual("false", scope(filler))


if __name__ == "__main__":
    unittest.main()
