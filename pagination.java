package com.btm.ibean.config;

import com.amazonaws.AmazonServiceException;
import com.amazonaws.SdkClientException;
import com.amazonaws.auth.InstanceProfileCredentialsProvider;
import com.amazonaws.regions.Region;
import com.amazonaws.regions.Regions;
import com.amazonaws.services.secretsmanager.AWSSecretsManager;
import com.amazonaws.services.secretsmanager.AWSSecretsManagerClientBuilder;
import com.amazonaws.services.secretsmanager.model.GetSecretValueRequest;
import com.amazonaws.services.secretsmanager.model.GetSecretValueResult;
import com.amazonaws.services.secretsmanager.model.ListSecretsRequest;
import com.amazonaws.services.secretsmanager.model.ListSecretsResult;
import com.amazonaws.services.secretsmanager.model.SecretListEntry;
import com.amazonaws.services.secretsmanager.model.Tag;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.datdatabind.JsonMappingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Pl.Properties;

import static com.btm.ibean.common.util.Constants.APPLICATION_TAG_FOR_AWS;

public class AWSSecretsConfigManager {

    private static final Logger logger = LogManager.getLogger(AWSSecretsConfigManager.class);
    private static final ObjectMapper mapper = new ObjectMapper();
    private static AWSSecretsConfigManager awsSecretsConfigManager;
    private ListSecretsResult listSecretsResult;
    private AWSSecretsManager secretsManager;
    private InstanceProfileCredentialsProvider credentialsProvider;

    private AWSSecretsConfigManager() {
        credentialsProvider = new InstanceProfileCredentialsProvider(false);
        secretsManager = AWSSecretsManagerClientBuilder.standard()
                .withRegion(getAWSRegion())
                .withCredentials(credentialsProvider)
                .build();
    }

    public static AWSSecretsConfigManager getInstance() {
        if (awsSecretsConfigManager == null) {
            awsSecretsConfigManager = new AWSSecretsConfigManager();
        }
        return awsSecretsConfigManager;
    }

    // Used for Junit Test case
    public AWSSecretsConfigManager(AWSSecretsManager secretsManager) {
        this.secretsManager = secretsManager;
    }

    public Properties loadConfigPropertiesFromAWSSecretsManager(Properties awsProperties, boolean isInitialization) {
        int secretCount = 0;
        try {
            long startTime = System.currentTimeMillis();

            // Retrieve the list of secrets from AWS Secrets Manager withith pagination
            ListSecretsRequest listSecretsRequest = new ListSecretsRequest();
            do {
                listSecretsResult = secretsManager.listSecrets(listSecretsRequest);
                logger.info("Found {} secrets in current page", listSecretsResult.getSecretList().size());

                for (SecretListEntry secret : listSecretsResult.getSecretList()) {
                    // Check if the secret has the desired tag
                    List<Tag> tags = secret.getTags();
                    String applicationTag = System.getenv(APPLICATION_TAG_FOR_AWS);
                    for (Tag tag : tags) {
                        if (tag.getValue().equals(applicationTag)) {
                            GetSecretValueRequest secretRequest = new GetSecretValueRequest()
                                    .withSecretId(secret.getName());
                            GetSecretValueResult secretResponse = secretsManager.getSecretValue(secretRequest);
                            String secretValue = secretResponse.getSecretString();

                            JsonNode jsonNode = mapper.readTree(secretValue);

                            Iterator<String> keys = jsonNode.fieldNames();
                            while (keys.hasNext()) {
                                String key = keys.next();
                                String valueNode = jsonNode.get(key).asText();
                                secretCount++;

                                // Set the key-value pair as a property
                                awsProperties.setProperty(key, valueNode);
                            }
                        }
                    }
                }

                listSecretsRequest.setNextToken(listSecretsResult.getNextToken());
            } while (listSecretsResult.getNextToken() != null);

            // Checking on application startup if no secrets are found
            if(secretCount == 0 && isInitialization) {
                throw new Exception("No secrets found in AWS Secrets Manager with the tag");
            }
            // Checking on application reload if no secrets are found
            if(secretCount == 0 && !isInitialization) {
                logger.error("No secrets found in AWS Secrets Manager with the tag:{}", System.getenv(APPLICATION_TAG_FOR_AWS));
                return null;
            }

            List<String> awsKeysList = new ArrayList<>();
            for (String name : awsProperties.stringPropertyNames()) {
                awsKeysList.add(name);
            }
            logger.info("Retrieved secrets from AWS: keys={}", awsKeysList);

            logger.info("[AWS-Secrets-Manager] Success: TT to load secrets from AWS:{} ms, Total secrets processed:{}", System.currentTimeMillis() - startTime, secretCount);

            return awsProperties;
        } catch (AmazonServiceException e) {
            logger.error("Amazon Service Exception in loading secrets from AWS Secrets Manager. ERR:{}", e.getMessage(), e);
        } catch (SdkClientException e) {
            logger.error("SDK Client Exception in loading secrets from AWS Secrets Manager. ERR:{}", e.getMessage(), e);
        } catch (JsonMappingException e) {
            logger.error("Failed to map JSON Structure from AWS Secrets Manager. ERR:{}", e.getMessage(), e);
        } catch (JsonProcessingException e) {
            logger.error("Error processing JSON data from AWS Secrets Manager. ERR:{}", e.getMessage(), e);
        } catch (Exception e) {
            logger.error("Exception in loading secrets from AWS Secrets Manager. ERR:{}", e.getMessage(), e);
        }
        return null;
    }

    protected String getAWSRegion() {
        Region currentRegion = Regions.getCurrentRegion();
        if (currentRegion != null) {
            logger.info("AWSSecretsConfigManager fetching current AWS region:{}", currentRegion.getName());
            return currentRegion.getName();
        } else {
            logger.error("Current region returned from AWS is null");
            return null;
        }
    }
}
