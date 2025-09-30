#!/bin/bash

echo "Setting up AWS Secrets Manager Multi-Region project..."

# Check Java version
java -version

# Check Maven installation
mvn -version

# Install dependencies
mvn clean install

echo "Setup complete!"
