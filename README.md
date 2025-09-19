# SAP Commerce Cloud OCC API Comparison Tool (Java)

This tool compares API responses from two different SAP Commerce Cloud OCC (Omni-Commerce Connect) instances and flags any differences found. It's useful for validating that two environments (e.g., development and production) are returning consistent data.

## Features

- Authenticates to SAP Commerce Cloud OCC APIs using OAuth client credentials
- Compares responses from multiple API endpoints across two environments
- Identifies differences in JSON structure, missing fields, and value mismatches
- Provides colorized console output for easy visualization of differences
- Supports saving differences to a JSON file for further analysis
- Allows ignoring specific fields that are expected to be different (e.g., timestamps, IDs)
- Integrates with Postman collections and environments

## Requirements

- Java 11 or higher
- Maven 3.6 or higher (for building)

## Building the Project

Clone the repository and build the project using Maven:

```bash
git clone https://github.com/yourusername/sap-occ-compare.git
cd sap-occ-compare
mvn clean package
```

This will create a JAR file with all dependencies in the `target` directory:
`target/occ-api-compare-1.0-SNAPSHOT-jar-with-dependencies.jar`

## Usage

### Command Line Interface

The tool can be run from the command line with various arguments:

```bash
java -jar occ-api-compare-1.0-SNAPSHOT-jar-with-dependencies.jar \
  --env-a-name "Development" \
  --env-a-base-url "https://dev-instance.api.commercecloud.sap/rest/v2/electronics-spa" \
  --env-a-auth-url "https://dev-instance.api.commercecloud.sap/authorizationserver/oauth/token" \
  --env-a-client-id "your-client-id" \
  --env-a-client-secret "your-client-secret" \
  --env-b-name "Production" \
  --env-b-base-url "https://prod-instance.api.commercecloud.sap/rest/v2/electronics-spa" \
  --env-b-auth-url "https://prod-instance.api.commercecloud.sap/authorizationserver/oauth/token" \
  --env-b-client-id "your-client-id" \
  --env-b-client-secret "your-client-secret" \
  --endpoints "products/1234,products/5678,categories/electronics" \
  --ignore-fields "modifiedTime,url" \
  --output-file "differences.json"
```

### Using a Configuration File

For convenience, you can also create a configuration file (JSON) and use it with the `CompareWithConfig` class:

```bash
java -cp occ-api-compare-1.0-SNAPSHOT-jar-with-dependencies.jar \
  com.sap.commerce.tools.CompareWithConfig --config config.json
```

Example configuration file:

```json
{
  "environment_a": {
    "name": "Development",
    "base_url": "https://dev-instance.api.commercecloud.sap/rest/v2/electronics-spa",
    "auth_url": "https://dev-instance.api.commercecloud.sap/authorizationserver/oauth/token",
    "client_id": "your-client-id-for-dev",
    "client_secret": "your-client-secret-for-dev"
  },
  "environment_b": {
    "name": "Production",
    "base_url": "https://prod-instance.api.commercecloud.sap/rest/v2/electronics-spa",
    "auth_url": "https://prod-instance.api.commercecloud.sap/authorizationserver/oauth/token",
    "client_id": "your-client-id-for-prod",
    "client_secret": "your-client-secret-for-prod"
  },
  "endpoints": [
    "products/1234",
    "products/5678",
    "categories/electronics",
    "carts/current"
  ],
  "ignore_fields": [
    "modifiedTime",
    "url",
    "images.url",
    "creationTime",
    "uuid"
  ],
  "output_file": "differences.json"
}
```

### Postman Integration

If you already have Postman collections and environments, you can use the `PostmanToConfig` tool to generate a configuration file:

```bash
java -cp occ-api-compare-1.0-SNAPSHOT-jar-with-dependencies.jar \
  com.sap.commerce.tools.PostmanToConfig \
  --collection my_collection.json \
  --env-a dev_environment.json \
  --env-b prod_environment.json \
  --output config.json \
  --ignore-fields "modifiedTime,url,images.url"
```

## Arguments

### Main CLI Arguments

| Argument | Description | Required |
|----------|-------------|----------|
| `--env-a-name` | Name of environment A | Yes |
| `--env-a-base-url` | Base URL for environment A OCC API | Yes |
| `--env-a-auth-url` | Auth URL for environment A | Yes |
| `--env-a-client-id` | Client ID for environment A | Yes |
| `--env-a-client-secret` | Client secret for environment A | Yes |
| `--env-b-name` | Name of environment B | Yes |
| `--env-b-base-url` | Base URL for environment B OCC API | Yes |
| `--env-b-auth-url` | Auth URL for environment B | Yes |
| `--env-b-client-id` | Client ID for environment B | Yes |
| `--env-b-client-secret` | Client secret for environment B | Yes |
| `--endpoints` | Comma-separated list of API endpoints to compare | Yes |
| `--ignore-fields` | Comma-separated list of fields to ignore in comparison | No |
| `--output-file` | File to save differences to (JSON format) | No |

### Config-Based Arguments

| Argument | Description | Required |
|----------|-------------|----------|
| `--config` | Path to the configuration JSON file | Yes |

### Postman Integration Arguments

| Argument | Description | Required |
|----------|-------------|----------|
| `--collection` | Path to Postman collection JSON file | No |
| `--env-a` | Path to Postman environment A JSON file | Yes |
| `--env-b` | Path to Postman environment B JSON file | Yes |
| `--output` | Output path for generated config file | No (default: config.json) |
| `--ignore-fields` | Comma-separated list of fields to ignore in comparison | No |

## Examples

### Compare Product Catalogs

```bash
java -jar occ-api-compare-1.0-SNAPSHOT-jar-with-dependencies.jar \
  --env-a-name "Development" \
  --env-a-base-url "https://dev-instance.api.commercecloud.sap/rest/v2/electronics-spa" \
  --env-a-auth-url "https://dev-instance.api.commercecloud.sap/authorizationserver/oauth/token" \
  --env-a-client-id "your-client-id" \
  --env-a-client-secret "your-client-secret" \
  --env-b-name "Production" \
  --env-b-base-url "https://prod-instance.api.commercecloud.sap/rest/v2/electronics-spa" \
  --env-b-auth-url "https://prod-instance.api.commercecloud.sap/authorizationserver/oauth/token" \
  --env-b-client-id "your-client-id" \
  --env-b-client-secret "your-client-secret" \
  --endpoints "catalogs" \
  --output-file "catalog_differences.json"
```

### Compare Multiple Product Details Using Configuration File

1. Create a configuration file `product_config.json`:

```json
{
  "environment_a": {
    "name": "Development",
    "base_url": "https://dev-instance.api.commercecloud.sap/rest/v2/electronics-spa",
    "auth_url": "https://dev-instance.api.commercecloud.sap/authorizationserver/oauth/token",
    "client_id": "your-client-id-for-dev",
    "client_secret": "your-client-secret-for-dev"
  },
  "environment_b": {
    "name": "Production",
    "base_url": "https://prod-instance.api.commercecloud.sap/rest/v2/electronics-spa",
    "auth_url": "https://prod-instance.api.commercecloud.sap/authorizationserver/oauth/token",
    "client_id": "your-client-id-for-prod",
    "client_secret": "your-client-secret-for-prod"
  },
  "endpoints": [
    "products/1234",
    "products/5678",
    "products/9012"
  ],
  "ignore_fields": [
    "modifiedTime",
    "url",
    "images.url"
  ],
  "output_file": "product_differences.json"
}
```

2. Run the comparison:

```bash
java -cp occ-api-compare-1.0-SNAPSHOT-jar-with-dependencies.jar \
  com.sap.commerce.tools.CompareWithConfig --config product_config.json
```

### Generate Configuration from Postman

```bash
java -cp occ-api-compare-1.0-SNAPSHOT-jar-with-dependencies.jar \
  com.sap.commerce.tools.PostmanToConfig \
  --collection my_collection.json \
  --env-a dev_environment.json \
  --env-b prod_environment.json \
  --output sap_config.json
```

## Output

The tool provides colorized console output showing:
- Which endpoints have differences
- The specific paths where differences were found
- The type of difference (value mismatch, missing in A, missing in B)
- The actual values from both environments

If an output file is specified, a detailed JSON report will be saved with all differences.

## Using as a Library

You can also use the tool programmatically in your own Java applications:

```java
import com.sap.commerce.tools.Environment;
import com.sap.commerce.tools.OCCApiComparer;

import java.util.Arrays;
import java.util.List;

public class MyComparison {
    public static void main(String[] args) {
        // Create environment objects
        Environment envA = new Environment(
            "Development",
            "https://dev-instance.api.commercecloud.sap/rest/v2/electronics-spa",
            "https://dev-instance.api.commercecloud.sap/authorizationserver/oauth/token",
            "your-client-id",
            "your-client-secret"
        );
        
        Environment envB = new Environment(
            "Production",
            "https://prod-instance.api.commercecloud.sap/rest/v2/electronics-spa",
            "https://prod-instance.api.commercecloud.sap/authorizationserver/oauth/token",
            "your-client-id",
            "your-client-secret"
        );
        
        // Create comparer
        OCCApiComparer comparer = new OCCApiComparer(envA, envB);
        
        try {
            // Define fields to ignore
            List<String> ignoreFields = Arrays.asList("modifiedTime", "url");
            
            // Compare an endpoint
            comparer.compareResponses("products/1234", null, ignoreFields);
            
            // Print differences
            comparer.printDifferences();
            
            // Save differences to file
            comparer.saveDifferencesToFile("differences.json");
        } finally {
            // Close resources
            comparer.close();
        }
    }
}
```

## Security Notes

- Client secrets are sensitive information. Do not hardcode them in your code or commit them to version control.
- Consider using environment variables or a secure vault for storing credentials.
- The tool uses HTTPS for all API calls to ensure secure communication.

## License

This project is licensed under the MIT License - see the LICENSE file for details.
