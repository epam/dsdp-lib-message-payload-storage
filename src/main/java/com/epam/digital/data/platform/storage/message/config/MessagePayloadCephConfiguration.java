/*
 * Copyright 2026 EPAM Systems.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *    https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.epam.digital.data.platform.storage.message.config;

import com.epam.digital.data.platform.integration.ceph.factory.CephS3Factory;
import com.epam.digital.data.platform.integration.ceph.service.CephService;
import com.epam.digital.data.platform.storage.message.repository.CephMessagePayloadRepository;
import com.epam.digital.data.platform.storage.message.repository.MessagePayloadRepository;
import com.epam.digital.data.platform.storage.message.service.MessagePayloadKeyProvider;
import com.epam.digital.data.platform.storage.message.service.MessagePayloadKeyProviderImpl;
import com.epam.digital.data.platform.storage.message.service.MessagePayloadStorageServiceImpl;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnClass({CephService.class})
@ConditionalOnProperty(prefix = "storage.message-payload", name = "type", havingValue = "ceph")
@RequiredArgsConstructor
public class MessagePayloadCephConfiguration {

  private final CephS3Factory cephFactory;

  @Bean
  @ConfigurationProperties(prefix = "storage.backend.ceph")
  public MessagePayloadCephStorageConfiguration configuration() {
    return new MessagePayloadCephStorageConfiguration();
  }

  @Bean
  public CephService cephService(MessagePayloadCephStorageConfiguration config) {
    return cephFactory.createCephService(config.getHttpEndpoint(),
        config.getAccessKey(), config.getSecretKey());
  }

  @Bean
  public MessagePayloadRepository cephMessagePayloadRepository(
      MessagePayloadCephStorageConfiguration configuration,
      CephService cephService,
      ObjectMapper objectMapper
  ) {
    return CephMessagePayloadRepository.builder()
        .cephBucketName(configuration.getBucket())
        .cephService(cephService)
        .objectMapper(objectMapper)
        .build();
  }

  @Bean
  public MessagePayloadKeyProvider messagePayloadKeyProvider() {
    return new MessagePayloadKeyProviderImpl();
  }

  @Bean
  public MessagePayloadStorageServiceImpl messagePayloadStorageService(
      MessagePayloadRepository cephMessagePayloadRepository,
      MessagePayloadKeyProvider messagePayloadKeyProvider
  ) {
    return MessagePayloadStorageServiceImpl.builder()
        .repository(cephMessagePayloadRepository)
        .keyProvider(messagePayloadKeyProvider)
        .build();
  }

  @Data
  public static class MessagePayloadCephStorageConfiguration {

    private String httpEndpoint;
    private String accessKey;
    private String secretKey;
    private String bucket;
  }
}
