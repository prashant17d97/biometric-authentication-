#!/bin/bash

# Script to run ktLint formatting and checking

echo "Running ktLint format..."
./gradlew ktLintFormat

# Check if the format command was successful
if [ $? -eq 0 ]; then
    echo "ktLint format completed successfully."
else
    echo "Error: ktLint format failed."
    exit 1
fi

echo "Running ktLint check..."
./gradlew ktLintCheck

# Check if the check command was successful
if [ $? -eq 0 ]; then
    echo "ktLint check completed successfully."
    echo "All Kotlin files conform to ktLint style guide."
else
    echo "Error: ktLint check failed."
    echo "Some files do not conform to ktLint style guide."
    exit 1
fi

echo "ktLint process completed successfully."
exit 0
