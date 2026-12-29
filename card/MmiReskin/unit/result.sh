#!/bin/sh
# Prints the result of the last test.
if [ -s /tmp/mmi-reskin.log ]; then cat /tmp/mmi-reskin.log; else echo "No test since the last start."; fi
