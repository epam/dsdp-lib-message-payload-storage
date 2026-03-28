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

package com.epam.digital.data.platform.storage.message.service;

import com.epam.digital.data.platform.storage.message.dto.MessagePayloadDto;

import java.util.Optional;

public interface MessagePayloadStorageService {

  /**
   * Put start message payload with generated key based on process definition key and uuid then
   * return generated key
   *
   * @param processDefinitionKey specified process definition key
   * @param uuid                 specified uuid
   * @param content              to put
   * @return generated content key
   */
  String putStartMessagePayload(String processDefinitionKey, String uuid,
                                MessagePayloadDto content);

  /**
   * Get message payload from storage by key
   *
   * @param key specified message payload key
   * @return {@link MessagePayloadDto} content representation (optional)
   */
  Optional<MessagePayloadDto> getMessagePayload(String processDefinitionKey, String key);

  /**
   * Delete message payload from storage by key
   *
   * @param key specified message payload key
   */
  void deleteMessagePayload(String processDefinitionKey, String key);
}
