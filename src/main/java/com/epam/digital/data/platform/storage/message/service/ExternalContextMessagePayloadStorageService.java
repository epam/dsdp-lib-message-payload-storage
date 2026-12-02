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
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.Optional;

@Slf4j
@RequiredArgsConstructor
public class ExternalContextMessagePayloadStorageService implements MessagePayloadStorageService {

  private final ExternalContextService externalContextService;
  private final IdmService idmService;

  public String putStartMessagePayload(String processDefinitionKey, String uuid,
                                       MessagePayloadDto content) {
    var step = new ApplicationStepInfo(
        uuid,
        ApplicationStepInfo.StepType.FORM_SUBMISSION,
        ApplicationStepInfo.Status.SUCCESS,
        ApplicationStepInfo.Form.builder().data(content.getData()).build(),
        null
    );

    externalContextService.putStep(uuid, processDefinitionKey, step, idmService.getClientAccessToken());

    return uuid;
  }

  public Optional<MessagePayloadDto> getMessagePayload(String processDefinitionKey, String key) {
    var step = externalContextService.getStep(key, processDefinitionKey, idmService.getClientAccessToken());

    return step
        .map(ApplicationStepInfo.class::cast)
        .map(applicationStepInfo -> new MessagePayloadDto(applicationStepInfo.form().getData()));
  }

  public void deleteMessagePayload(String processDefinitionKey, String key) {
    externalContextService.deleteStep(key, processDefinitionKey, idmService.getClientAccessToken());
  }
}
