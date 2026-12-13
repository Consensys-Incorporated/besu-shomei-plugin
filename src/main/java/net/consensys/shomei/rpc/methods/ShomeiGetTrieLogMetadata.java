/*
 * Copyright ConsenSys 2023
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file except in compliance with
 * the License. You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software distributed under the License is distributed on
 * an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the License for the
 * specific language governing permissions and limitations under the License.
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package net.consensys.shomei.rpc.methods;

import net.consensys.shomei.trielog.PluginTrieLogLayer;

import org.hyperledger.besu.plugin.services.TrieLogService;
import org.hyperledger.besu.plugin.services.rpc.PluginRpcRequest;

public class ShomeiGetTrieLogMetadata implements PluginRpcMethod {
  private volatile TrieLogService trieLogService;

  /** Wires the service this method uses. Called from the plugin's start(). */
  public void init(final TrieLogService trieLogService) {
    this.trieLogService = trieLogService;
  }

  @Override
  public String getNamespace() {
    return "shomei";
  }

  @Override
  public String getName() {
    return "getTrieLogMetadata";
  }

  @Override
  public Object execute(PluginRpcRequest rpcRequest) {
    var params = rpcRequest.getParams();
    Long blockNumber = Long.parseLong(params[0].toString());
    return trieLogService()
        .getTrieLogProvider()
        .getTrieLogLayer(blockNumber)
        .filter(t -> t instanceof PluginTrieLogLayer)
        .map(t -> (PluginTrieLogLayer) t)
        .orElse(null);
  }

  private TrieLogService trieLogService() {
    final TrieLogService service = trieLogService;
    if (service == null) {
      throw new IllegalStateException(
          getNamespace() + "_" + getName() + " used before the plugin's start phase wired it");
    }
    return service;
  }
}
