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
package net.consensys.shomei.rpc;

import net.consensys.shomei.rpc.methods.PluginRpcMethod;
import net.consensys.shomei.rpc.methods.ShomeiGetTrieLog;
import net.consensys.shomei.rpc.methods.ShomeiGetTrieLogMetadata;
import net.consensys.shomei.rpc.methods.ShomeiGetTrieLogsByRange;
import net.consensys.shomei.trielog.ZkTrieLogFactory;

import java.util.List;

import com.google.auto.service.AutoService;
import org.hyperledger.besu.plugin.BesuPlugin;
import org.hyperledger.besu.plugin.RegistrationContext;
import org.hyperledger.besu.plugin.StartContext;
import org.hyperledger.besu.plugin.services.RpcEndpointRegistry;
import org.hyperledger.besu.plugin.services.TrieLogService;
import org.hyperledger.besu.plugin.services.trielogs.TrieLogFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@AutoService(BesuPlugin.class)
public class BesuShomeiRpcPlugin implements BesuPlugin {
  private static final Logger LOG = LoggerFactory.getLogger(BesuShomeiRpcPlugin.class);
  private final ShomeiGetTrieLogsByRange getTrieLogsByRange = new ShomeiGetTrieLogsByRange();
  private final ShomeiGetTrieLog getTrieLog = new ShomeiGetTrieLog();
  private final ShomeiGetTrieLogMetadata getTrieLogMetadata = new ShomeiGetTrieLogMetadata();

  @Override
  public void register(final RegistrationContext context) {
    LOG.debug("Registering RPC plugins");
    final List<PluginRpcMethod> methods =
        List.of(getTrieLogsByRange, getTrieLog, getTrieLogMetadata);
    final RpcEndpointRegistry rpcEndpointRegistry =
        context.getBesuService(RpcEndpointRegistry.class);
    methods.forEach(
        method -> {
          LOG.info(
              "Registering RPC plugin endpoint {}_{}", method.getNamespace(), method.getName());
          rpcEndpointRegistry.registerRPCEndpoint(
              method.getNamespace(), method.getName(), method::execute);
        });
  }

  @Override
  public void start(final StartContext context) {
    // ZkTrieLogPlugin publishes the trielog service during registration. Besu refuses calls to
    // these methods until every plugin's start() has returned, so wiring them here is in time.
    final TrieLogService trieLogService =
        context
            .getPluginService(TrieLogService.class)
            .orElseThrow(
                () ->
                    new IllegalStateException(
                        "shomei RPC methods need ZkTrieLogPlugin, which is not loaded"));
    final TrieLogFactory trieLogFactory =
        trieLogService
            .getTrieLogFactory()
            .orElseThrow(
                () -> new IllegalStateException("TrieLogService provides no TrieLogFactory"));
    if (!(trieLogFactory instanceof ZkTrieLogFactory zkTrieLogFactory)) {
      throw new IllegalStateException(
          "shomei RPC methods need a ZkTrieLogFactory, found "
              + trieLogFactory.getClass().getName());
    }
    getTrieLogsByRange.init(trieLogService, zkTrieLogFactory);
    getTrieLog.init(trieLogService, zkTrieLogFactory);
    getTrieLogMetadata.init(trieLogService);
  }

  @Override
  public void stop() {
    // no-op
  }
}
