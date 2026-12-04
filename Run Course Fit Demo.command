#!/bin/sh
# Finder launcher for the fictional UC-05 demonstration.
project_dir=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
"$project_dir/run.sh" --catalog "$project_dir/examples/fit-courses.json"
status=$?
if [ "$status" -ne 0 ]; then
    printf '\nLaunch failed. Press Enter to close this window.\n'
    read -r ignored
fi
exit "$status"
