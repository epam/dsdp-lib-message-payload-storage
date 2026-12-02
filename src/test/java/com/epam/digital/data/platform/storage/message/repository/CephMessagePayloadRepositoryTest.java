/*
 * Copyright 2026 EPAM Systems.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 */

package com.epam.digital.data.platform.storage.message.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import com.epam.digital.data.platform.integration.ceph.service.CephService;
import com.epam.digital.data.platform.storage.message.dto.MessagePayloadDto;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import tools.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CephMessagePayloadRepositoryTest {

  private static final String BUCKET_NAME = "bucket";

  @Mock
  private CephService cephService;

  private MessagePayloadRepository messagePayloadRepository;

  @BeforeEach
  void setUp() {
    messagePayloadRepository = CephMessagePayloadRepository.builder()
        .cephBucketName(BUCKET_NAME)
        .cephService(cephService)
        .jsonMapper(JsonMapper.builder().build())
        .build();
  }

  @Test
  void testPutMessagePayload() {
    var key = "key";
    var messagePayloadDto = MessagePayloadDto.builder()
        .data(Map.of("testField", "testValue"))
        .build();

    messagePayloadRepository.putMessagePayload(key, messagePayloadDto);

    verify(cephService).put(eq(BUCKET_NAME), eq(key),
        eq("{\"data\":{\"testField\":\"testValue\"}}"));
  }

  @Test
  void testPutMessagePayloadThrowsExceptionOnSerializationError() {
    var key = "key";
    Map<String, Object> selfReferencing = new HashMap<>();
    selfReferencing.put("self", selfReferencing);

    var messagePayloadDto = MessagePayloadDto.builder()
        .data(selfReferencing)
        .build();

    assertThatThrownBy(() -> messagePayloadRepository.putMessagePayload(key, messagePayloadDto))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Couldn't serialize message payload")
        .hasCauseInstanceOf(tools.jackson.core.JacksonException.class);

    verifyNoInteractions(cephService);
  }

  @Test
  void testGetMessagePayload() {
    var key = "key";
    var json = "{\"data\":{\"testField\":\"testValue\"}}";

    when(cephService.getAsString(BUCKET_NAME, key)).thenReturn(Optional.of(json));

    var result = messagePayloadRepository.getMessagePayload(key);

    assertThat(result).isPresent();
    assertThat(result.get().getData()).isNotNull()
        .containsEntry("testField", "testValue");
  }

  @Test
  void testGetMessagePayloadWhenNotFound() {
    var key = "key";

    when(cephService.getAsString(BUCKET_NAME, key)).thenReturn(Optional.empty());

    var result = messagePayloadRepository.getMessagePayload(key);

    assertThat(result).isEmpty();
  }

  @Test
  void testGetMessagePayloadThrowsExceptionOnDeserializationError() {
    var key = "key";
    var invalidJson = "not a valid json";

    when(cephService.getAsString(BUCKET_NAME, key)).thenReturn(Optional.of(invalidJson));

    assertThatThrownBy(() -> messagePayloadRepository.getMessagePayload(key))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Couldn't deserialize message payload")
        .hasCauseInstanceOf(tools.jackson.core.JacksonException.class);
  }

  @Test
  void testDeleteMessagePayload() {
    var key1 = "key1";
    var key2 = "key2";

    messagePayloadRepository.delete(key1, key2);

    verify(cephService).delete(BUCKET_NAME, Set.of(key1, key2));
  }

  @Test
  void testDeleteMessagePayloadWithSingleKey() {
    var key = "key";

    messagePayloadRepository.delete(key);

    verify(cephService).delete(BUCKET_NAME, Set.of(key));
  }
}