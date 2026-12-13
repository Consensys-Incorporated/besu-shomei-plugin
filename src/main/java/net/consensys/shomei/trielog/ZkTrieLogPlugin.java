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
package net.consensys.shomei.trielog;

import net.consensys.shomei.blocktracing.ZkBlockImportTracerProvider;
import net.consensys.shomei.cli.ShomeiCliOptions;
import net.consensys.shomei.context.ShomeiContext;
import net.consensys.shomei.context.ShomeiContext.ShomeiContextImpl;

import com.google.auto.service.AutoService;
import org.hyperledger.besu.plugin.BesuPlugin;
import org.hyperledger.besu.plugin.RegistrationContext;
import org.hyperledger.besu.plugin.StartContext;
import org.hyperledger.besu.plugin.services.BlockImportTracerProvider;
import org.hyperledger.besu.plugin.services.BlockchainService;
import org.hyperledger.besu.plugin.services.PicoCLIOptions;
import org.hyperledger.besu.plugin.services.TrieLogService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@AutoService(BesuPlugin.class)
public class ZkTrieLogPlugin implements BesuPlugin {
  private static final Logger LOG = LoggerFactory.getLogger(ZkTrieLogPlugin.class);
  private static final String NAME = "shomei";
  private static ShomeiContext ctx = ShomeiContextImpl.getOrCreate();
  private ZkTrieLogService trieLogService;
  private ZkBlockImportTracerProvider tracerProvider;

  @Override
  public void defineOptions(final PicoCLIOptions options) {
    LOG.debug("Adding command line params");
    options.addPicoCLIOptions(NAME, ctx.getCliOptions());
  }

  @Override
  public void register(final RegistrationContext context) {
    LOG.info("Registering ZkTrieLog plugin");
    final ShomeiCliOptions options = ctx.getCliOptions();
    validate(options);

    ZkTrieLogFactory trieLogFactory = new ZkTrieLogFactory(ctx);
    trieLogService = new ZkTrieLogService(ctx);
    ctx.setZkTrieLogService(trieLogService);
    ctx.setZkTrieLogFactory(trieLogFactory);

    context.registerService(TrieLogService.class, trieLogService);

    if (options.enableZkTracer) {
      tracerProvider = new ZkBlockImportTracerProvider(ctx);
      ctx.setBlockImportTraceProvider(tracerProvider);
      context.registerService(BlockImportTracerProvider.class, tracerProvider);
    }
  }

  @Override
  public void start(final StartContext context) {
    if (tracerProvider != null) {
      // BlockchainService is a start-phase service: hand it to the provider published in register()
      tracerProvider.init(context.getBesuService(BlockchainService.class));
    }
  }

  @Override
  public void stop() {
    if (trieLogService != null) {
      trieLogService.close();
    }
  }

  private static void validate(final ShomeiCliOptions options) {
    if (options.zkTraceComparisonMask > 0 && !options.enableZkTracer) {
      throw new IllegalArgumentException(
          ShomeiCliOptions.OPTION_SHOMEI_ZKTRACE_COMPARISON_MODE
              + " requires "
              + ShomeiCliOptions.OPTION_SHOMEI_ENABLE_ZKTRACER
              + "=true");
    }
  }
}
