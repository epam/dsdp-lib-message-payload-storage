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

package com.epam.digital.data.platform.storage.message.service;

import com.epam.digital.data.platform.client.ExternalContextService;
import com.epam.digital.data.platform.integration.idm.service.IdmService;
import com.epam.digital.data.platform.model.ApplicationStepInfo;
import com.epam.digital.data.platform.storage.message.dto.MessagePayloadDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExternalContextMessagePayloadStorageServiceTest {

  private static final String ACCESS_TOKEN = "test-access-token";
  private static final String PROCESS_DEFINITION_KEY = "test-process-def-key";
  private static final String UUID_KEY = UUID.randomUUID().toString();

  @Mock
  private ExternalContextService externalContextService;

  @Mock
  private IdmService idmService;

  private ExternalContextMessagePayloadStorageService storageService;

  @BeforeEach
  void setUp() {
    storageService = new ExternalContextMessagePayloadStorageService(
        externalContextService,
        idmService
    );
    when(idmService.getClientAccessToken()).thenReturn(ACCESS_TOKEN);
  }

  @Test
  void testPutStartMessagePayload_shouldPutStepWithCorrectData() {
    // Given
    Map<String, Object> testData = Map.of(
        "field1", "value1",
        "field2", 42
    );
    MessagePayloadDto messagePayload = MessagePayloadDto.builder()
        .data(testData)
        .build();

    ArgumentCaptor<ApplicationStepInfo> stepCaptor = ArgumentCaptor.forClass(ApplicationStepInfo.class);

    // When
    String result = storageService.putStartMessagePayload(PROCESS_DEFINITION_KEY, UUID_KEY, messagePayload);

    // Then
    assertThat(result).isEqualTo(UUID_KEY);

    verify(externalContextService).putStep(
        eq(UUID_KEY),
        eq(PROCESS_DEFINITION_KEY),
        stepCaptor.capture(),
        eq(ACCESS_TOKEN)
    );

    ApplicationStepInfo capturedStep = stepCaptor.getValue();
    assertThat(capturedStep).isNotNull();
    assertThat(capturedStep.form()).isNotNull();
    assertThat(capturedStep.form().getData()).isEqualTo(testData);

    verify(idmService).getClientAccessToken();
  }

  @Test
  void testPutStartMessagePayload_withEmptyData() {
    // Given
    Map<String, Object> emptyData = Map.of();
    MessagePayloadDto messagePayload = MessagePayloadDto.builder()
        .data(emptyData)
        .build();

    ArgumentCaptor<ApplicationStepInfo> stepCaptor = ArgumentCaptor.forClass(ApplicationStepInfo.class);

    // When
    String result = storageService.putStartMessagePayload(PROCESS_DEFINITION_KEY, UUID_KEY, messagePayload);

    // Then
    assertThat(result).isEqualTo(UUID_KEY);

    verify(externalContextService).putStep(
        eq(UUID_KEY),
        eq(PROCESS_DEFINITION_KEY),
        stepCaptor.capture(),
        eq(ACCESS_TOKEN)
    );

    ApplicationStepInfo capturedStep = stepCaptor.getValue();
    assertThat(capturedStep.form().getData()).isEmpty();
  }

  @Test
  void testGetMessagePayload_shouldReturnPayloadWhenStepExists() {
    // Given
    Map<String, Object> testData = Map.of(
        "testField", "testValue",
        "numericField", 123
    );
    ApplicationStepInfo.Form form = ApplicationStepInfo.Form.builder()
        .data(testData)
        .build();
    ApplicationStepInfo stepInfo = new ApplicationStepInfo(
        UUID_KEY,
        ApplicationStepInfo.StepType.FORM_SUBMISSION,
        ApplicationStepInfo.Status.SUCCESS,
        form,
        null
    );

    when(externalContextService.getStep(UUID_KEY, PROCESS_DEFINITION_KEY, ACCESS_TOKEN))
        .thenReturn(Optional.of(stepInfo));

    // When
    Optional<MessagePayloadDto> result = storageService.getMessagePayload(PROCESS_DEFINITION_KEY, UUID_KEY);

    // Then
    assertThat(result).isPresent();
    assertThat(result.get().getData()).isEqualTo(testData);
    assertThat(result.get().getData())
        .containsEntry("testField", "testValue")
        .containsEntry("numericField", 123);

    verify(externalContextService).getStep(UUID_KEY, PROCESS_DEFINITION_KEY, ACCESS_TOKEN);
    verify(idmService).getClientAccessToken();
  }

  @Test
  void testGetMessagePayload_shouldReturnEmptyWhenStepDoesNotExist() {
    // Given
    when(externalContextService.getStep(UUID_KEY, PROCESS_DEFINITION_KEY, ACCESS_TOKEN))
        .thenReturn(Optional.empty());

    // When
    Optional<MessagePayloadDto> result = storageService.getMessagePayload(PROCESS_DEFINITION_KEY, UUID_KEY);

    // Then
    assertThat(result).isEmpty();

    verify(externalContextService).getStep(UUID_KEY, PROCESS_DEFINITION_KEY, ACCESS_TOKEN);
    verify(idmService).getClientAccessToken();
  }

  @Test
  void testGetMessagePayload_withEmptyData() {
    // Given
    Map<String, Object> emptyData = Map.of();
    ApplicationStepInfo.Form form = ApplicationStepInfo.Form.builder()
        .data(emptyData)
        .build();
    ApplicationStepInfo stepInfo = new ApplicationStepInfo(
        UUID_KEY,
        ApplicationStepInfo.StepType.FORM_SUBMISSION,
        ApplicationStepInfo.Status.SUCCESS,
        form,
        null
    );

    when(externalContextService.getStep(UUID_KEY, PROCESS_DEFINITION_KEY, ACCESS_TOKEN))
        .thenReturn(Optional.of(stepInfo));

    // When
    Optional<MessagePayloadDto> result = storageService.getMessagePayload(PROCESS_DEFINITION_KEY, UUID_KEY);

    // Then
    assertThat(result).isPresent();
    assertThat(result.get().getData()).isEmpty();
  }

  @Test
  void testDeleteMessagePayload_shouldCallDeleteStep() {
    // When
    storageService.deleteMessagePayload(PROCESS_DEFINITION_KEY, UUID_KEY);

    // Then
    verify(externalContextService).deleteStep(UUID_KEY, PROCESS_DEFINITION_KEY, ACCESS_TOKEN);
    verify(idmService).getClientAccessToken();
  }

  @Test
  void testDeleteMessagePayload_withDifferentProcessDefinitionKey() {
    // Given
    String anotherProcessDefKey = "another-process-key";
    String anotherUuidKey = UUID.randomUUID().toString();

    // When
    storageService.deleteMessagePayload(anotherProcessDefKey, anotherUuidKey);

    // Then
    verify(externalContextService).deleteStep(anotherUuidKey, anotherProcessDefKey, ACCESS_TOKEN);
    verify(idmService).getClientAccessToken();
  }

  @Test
  void testPutStartMessagePayload_shouldUseAccessTokenFromIdmService() {
    // Given
    String customAccessToken = "custom-token";
    when(idmService.getClientAccessToken()).thenReturn(customAccessToken);

    MessagePayloadDto messagePayload = MessagePayloadDto.builder()
        .data(Map.of("key", "value"))
        .build();

    // When
    storageService.putStartMessagePayload(PROCESS_DEFINITION_KEY, UUID_KEY, messagePayload);

    // Then
    verify(externalContextService).putStep(
        eq(UUID_KEY),
        eq(PROCESS_DEFINITION_KEY),
        org.mockito.ArgumentMatchers.any(ApplicationStepInfo.class),
        eq(customAccessToken)
    );
  }

  @Test
  void testGetMessagePayload_shouldUseAccessTokenFromIdmService() {
    // Given
    String customAccessToken = "custom-token";
    when(idmService.getClientAccessToken()).thenReturn(customAccessToken);
    when(externalContextService.getStep(UUID_KEY, PROCESS_DEFINITION_KEY, customAccessToken))
        .thenReturn(Optional.empty());

    // When
    storageService.getMessagePayload(PROCESS_DEFINITION_KEY, UUID_KEY);

    // Then
    verify(externalContextService).getStep(UUID_KEY, PROCESS_DEFINITION_KEY, customAccessToken);
  }

  @Test
  void testDeleteMessagePayload_shouldUseAccessTokenFromIdmService() {
    // Given
    String customAccessToken = "custom-token";
    when(idmService.getClientAccessToken()).thenReturn(customAccessToken);

    // When
    storageService.deleteMessagePayload(PROCESS_DEFINITION_KEY, UUID_KEY);

    // Then
    verify(externalContextService).deleteStep(UUID_KEY, PROCESS_DEFINITION_KEY, customAccessToken);
  }

  @Test
  void testPutStartMessagePayload_withComplexDataStructure() {
    // Given
    Map<String, Object> complexData = Map.of(
        "simpleField", "value",
        "numericField", 100,
        "booleanField", true
    );
    MessagePayloadDto messagePayload = MessagePayloadDto.builder()
        .data(complexData)
        .build();

    ArgumentCaptor<ApplicationStepInfo> stepCaptor = ArgumentCaptor.forClass(ApplicationStepInfo.class);

    // When
    String result = storageService.putStartMessagePayload(PROCESS_DEFINITION_KEY, UUID_KEY, messagePayload);

    // Then
    assertThat(result).isEqualTo(UUID_KEY);

    verify(externalContextService).putStep(
        eq(UUID_KEY),
        eq(PROCESS_DEFINITION_KEY),
        stepCaptor.capture(),
        eq(ACCESS_TOKEN)
    );

    ApplicationStepInfo capturedStep = stepCaptor.getValue();
    Map<String, Object> capturedData = capturedStep.form().getData();
    assertThat(capturedData)
        .containsEntry("simpleField", "value")
        .containsEntry("numericField", 100)
        .containsEntry("booleanField", true);
  }
}
