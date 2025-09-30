package com.aws.secretsmanager.config;

import com.amazonaws.auth.DefaultAWSCredentialsProviderChain;
import com.amazonaws.regions.Regions;
import com.amazonaws.services.secretsmanager.AWSSecretsManager;
import com.amazonaws.services.secretsmanager.AWSSecretsManagerClientBuilder;
import com.amazonaws.services.secretsmanager.model.*;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.*;

public class AWSSecretsConfigManager {
    private static final Logger logger = LogManager.getLogger(AWSSecretsConfigManager.class);
    private static AWSSecretsConfigManager instance;
    private final Map<Regions, AWSSecretsManager> secretsManagers;

    private static final List<Regions> REGIONS = Arrays.asList(
            Regions.US_EAST_1,
            Regions.EU_WEST_1,
            Regions.EU_CENTRAL_1
    );

    private AWSSecretsConfigManager() {
        secretsManagers = new HashMap<>();
        for (Regions region : REGIONS) {
            secretsManagers.put(region, AWSSecretsManagerClientBuilder.standard()
                    .withRegion(region)
                    .withCredentials(new DefaultAWSCredentialsProviderChain())
                    .build());
        }
    }

    public static AWSSecretsConfigManager getInstance() {
        if (instance == null) {
            instance = new AWSSecretsConfigManager();
        }
        return instance;
    }

    public Map<String, String> getSecrets(String tagKey, String tagValue) {
        Map<String, String> allSecrets = new HashMap<>();
        for (Regions region : REGIONS) {
            allSecrets.putAll(getSecretsForRegion(region, tagKey, tagValue));
        }
        return allSecrets;
    }

    private Map<String, String> getSecretsForRegion(Regions region, String tagKey, String tagValue) {
        Map<String, String> secrets = new HashMap<>();
        AWSSecretsManager client = secretsManagers.get(region);
        String nextToken = null;

        do {
            ListSecretsRequest request = new ListSecretsRequest().withMaxResults(100);
            if (nextToken != null) {
                request.setNextToken(nextToken);
            }

            ListSecretsResult result = client.listSecrets(request);

            for (SecretListEntry secret : result.getSecretList()) {
                if (hasMatchingTag(secret, tagKey, tagValue)) {
                    String secretValue = getSecretValue(client, secret.getName());
                    if (secretValue != null) {
                        secrets.put(secret.getName(), secretValue);
                    }
                }
            }

            nextToken = result.getNextToken();
        } while (nextToken != null);

        logger.info("Retrieved {} secrets from region {}", secrets.size(), region);
        return secrets;
    }

    private boolean hasMatchingTag(SecretListEntry secret, String tagKey, String tagValue) {
        return secret.getTags().stream()
                .anyMatch(tag -> tag.getKey().equals(tagKey) && tag.getValue().equals(tagValue));
    }

    private String getSecretValue(AWSSecretsManager client, String secretName) {
        try {
            GetSecretValueResult result = client.getSecretValue(new GetSecretValueRequest().withSecretId(secretName));
            return result.getSecretString();
        } catch (Exception e) {
            logger.error("Error retrieving secret value for {}: {}", secretName, e.getMessage());
            return null;
        }
    }
}
