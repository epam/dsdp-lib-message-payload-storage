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

import com.epam.digital.data.platform.storage.message.repository.MessagePayloadKeyValueRepository;
import com.epam.digital.data.platform.storage.message.repository.MessagePayloadRepository;
import com.epam.digital.data.platform.storage.message.repository.RedisMessagePayloadRepository;
import com.epam.digital.data.platform.storage.message.service.MessagePayloadKeyProvider;
import com.epam.digital.data.platform.storage.message.service.MessagePayloadKeyProviderImpl;
import com.epam.digital.data.platform.storage.message.service.MessagePayloadStorageServiceImpl;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.base.Splitter;
import io.lettuce.core.internal.HostAndPort;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.RedisSentinelConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.RedisKeyValueAdapter;
import org.springframework.data.redis.core.RedisKeyValueTemplate;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.mapping.RedisMappingContext;
import org.springframework.data.redis.repository.support.RedisRepositoryFactory;
import org.springframework.data.redis.serializer.StringRedisSerializer;
import org.springframework.data.repository.core.support.RepositoryFactorySupport;

@ConditionalOnProperty(prefix = "storage.message-payload", name = "type", havingValue = "redis")
@Configuration
@RequiredArgsConstructor
public class MessagePayloadRedisConfiguration {

  @Bean
  @ConfigurationProperties(prefix = "storage.backend.redis")
  public MessagePayloadRedisStorageConfiguration messagePayloadRedisStorageConfiguration() {
    return new MessagePayloadRedisStorageConfiguration();
  }

  @Bean
  @ConditionalOnMissingBean(RedisConnectionFactory.class)
  public RedisConnectionFactory redisConnectionFactory(
      MessagePayloadRedisStorageConfiguration configuration) {
    var redisSentinelConfig = new RedisSentinelConfiguration();

    redisSentinelConfig.setMaster(configuration.getSentinel().getMaster());
    redisSentinelConfig.setUsername(configuration.getUsername());
    redisSentinelConfig.setPassword(configuration.getPassword());

    var nodes = Splitter.on(',')
        .trimResults()
        .omitEmptyStrings()
        .splitToList(configuration.getSentinel().getNodes())
        .stream()
        .map(HostAndPort::parse)
        .toList();

    for (HostAndPort node : nodes) {
      redisSentinelConfig.sentinel(node.getHostText(), node.getPort());
    }

    var connectionFactory = new LettuceConnectionFactory(redisSentinelConfig);
    connectionFactory.afterPropertiesSet();
    return connectionFactory;
  }

  @Bean
  @ConditionalOnMissingBean
  public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory connectionFactory) {
    RedisTemplate<String, Object> redisTemplate = new RedisTemplate<>();
    redisTemplate.setConnectionFactory(connectionFactory);
    redisTemplate.setKeySerializer(new StringRedisSerializer());
    redisTemplate.afterPropertiesSet();
    return redisTemplate;
  }

  @Bean
  public MessagePayloadKeyValueRepository messagePayloadKeyValueRepository(
      RedisTemplate<String, Object> template) {
    RedisKeyValueAdapter keyValueAdapter = new RedisKeyValueAdapter(
        template.opsForHash().getOperations());
    RedisKeyValueTemplate keyValueTemplate = new RedisKeyValueTemplate(keyValueAdapter,
        new RedisMappingContext());

    RepositoryFactorySupport factory = new RedisRepositoryFactory(keyValueTemplate);
    return factory.getRepository(MessagePayloadKeyValueRepository.class);
  }

  @Bean
  public MessagePayloadRepository redisMessagePayloadRepository(
      MessagePayloadKeyValueRepository messagePayloadKeyValueRepository,
      ObjectMapper objectMapper) {
    return RedisMessagePayloadRepository.builder()
        .objectMapper(objectMapper)
        .repository(messagePayloadKeyValueRepository)
        .build();
  }

  @Bean
  public MessagePayloadKeyProvider newMessagePayloadKeyProvider() {
    return new MessagePayloadKeyProviderImpl();
  }

  @Bean
  public MessagePayloadStorageServiceImpl redisMessagePayloadStorageService(
      MessagePayloadKeyProvider keyProvider,
      MessagePayloadRepository messagePayloadRepository) {
    return MessagePayloadStorageServiceImpl.builder()
        .repository(messagePayloadRepository)
        .keyProvider(keyProvider)
        .build();
  }

  @Data
  public static class MessagePayloadRedisStorageConfiguration {

    private String password;
    private String username;
    private MessagePayloadSentinelConfiguration sentinel;
  }

  @Data
  public static class MessagePayloadSentinelConfiguration {

    private String password;
    private String username;
    private String nodes;
    private String master;
  }
}
