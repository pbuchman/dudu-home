"""Reject emulator captures hidden by a system error without logging window contents."""


def check_capture_windows(run):
    report = run("shell", "dumpsys", "window", "windows")
    if isinstance(report, bytes):
        report = report.decode(errors="replace")
    if "Window{" not in report:
        raise RuntimeError("Cannot verify emulator windows")
    if any(title in report for title in ("Application Not Responding:", "Application Error:")):
        raise RuntimeError("System error dialog may obscure the capture. Repeat on a healthy emulator.")
