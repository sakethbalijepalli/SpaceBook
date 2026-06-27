package com.spacebook.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

/**
 * Creates an {@link S3Presigner} bean only when an S3 bucket and region are configured, so the
 * application (and tests) start cleanly without AWS credentials. When the bean is absent, the
 * upload endpoint degrades to a clear 503.
 */
@Configuration
@ConditionalOnExpression("!'${spacebook.aws.s3.bucket:}'.isEmpty() and !'${spacebook.aws.s3.region:}'.isEmpty()")
public class S3Config {

    @Value("${spacebook.aws.s3.region}")
    private String region;

    @Value("${spacebook.aws.s3.access-key:}")
    private String accessKey;

    @Value("${spacebook.aws.s3.secret-key:}")
    private String secretKey;

    /**
     * Builds the S3 presigner. Uses static credentials when both an access key and secret key are
     * configured; otherwise falls back to the default AWS credentials provider chain (env, profile,
     * instance role, etc.).
     *
     * @return the configured S3 presigner
     */
    @Bean
    public S3Presigner s3Presigner() {
        S3Presigner.Builder builder = S3Presigner.builder().region(Region.of(region));

        if (!accessKey.isBlank() && !secretKey.isBlank()) {
            builder.credentialsProvider(StaticCredentialsProvider.create(
                    AwsBasicCredentials.create(accessKey, secretKey)));
        } else {
            builder.credentialsProvider(DefaultCredentialsProvider.create());
        }

        return builder.build();
    }
}
