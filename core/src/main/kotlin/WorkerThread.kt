/* Copyright 2023 DSTestRunner Contributors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

import logger.Logger
import reporter.ReporterSession
import storage.ValueStorage
import test.TestBuilder


class WorkerThread(private val testClassName: String) : Runnable {
    override fun run() {
        Logger.info("Test started: $testClassName")
        ReporterSession.createSession()
        try {
            val test = Class.forName(testClassName).getDeclaredConstructor().newInstance() as TestBuilder
            test.run()
        } finally {
            ReporterSession.closeSession()
            ValueStorage.clear()
            Logger.info("Test finished: $testClassName")
        }
    }
}