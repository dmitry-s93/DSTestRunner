/* Copyright 2024 DSTestRunner Contributors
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

package reporter.database

import kotlin.time.Clock
import kotlin.time.Instant
import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.java.javaUUID
import org.jetbrains.exposed.v1.datetime.timestamp
import java.util.UUID


object ProjectsTable : Table("projects") {
    val idRow: Column<UUID> = javaUUID("id")
    val nameRow: Column<String> = varchar("name", length = 100).uniqueIndex()
    val descriptionRow: Column<String?> = varchar("description", length = 500).nullable()
    val baselineImagesBaseDirRow: Column<String?> = text("baseline_images_base_dir").nullable()
    val actualImagesBaseDirRow: Column<String?> = text("actual_images_base_dir").nullable()
    val versionRow: Column<Long> = long("version").default(1)
    val createdAtRow: Column<Instant> = timestamp("created_at")
    val updatedAtRow: Column<Instant> = timestamp("updated_at")

    override val primaryKey = PrimaryKey(idRow)
}

object RunsTable : Table("runs") {
    val idRow: Column<UUID> = javaUUID("id")
    val projectIdRow: Column<UUID> = javaUUID("project_id") references ProjectsTable.idRow
    val nameRow: Column<String?> = varchar("name", length = 255).nullable()
    val startedAtRow: Column<Instant> = timestamp("started_at")
    val finishedAtRow: Column<Instant?> = timestamp("finished_at").nullable()
    val threadsRow: Column<Int> = integer("threads")
    val testsRow: Column<Int> = integer("tests")
    val versionRow: Column<Long> = long("version").default(1)
    val createdAtRow: Column<Instant> = timestamp("created_at")
    val updatedAtRow: Column<Instant> = timestamp("updated_at")

    override val primaryKey = PrimaryKey(idRow)
}

object TestsTable : Table("tests") {
    val idRow: Column<UUID> = javaUUID("id")
    val projectIdRow: Column<UUID> = javaUUID("project_id") references ProjectsTable.idRow
    val runIdRow: Column<UUID> = javaUUID("run_id") references RunsTable.idRow
    val identifierRow: Column<String> = varchar("identifier", length = 255)
    val nameRow: Column<String> = varchar("name", length = 500)
    val startTimeRow: Column<Instant> = timestamp("start_time")
    val endTimeRow: Column<Instant> = timestamp("end_time")

    override val primaryKey = PrimaryKey(idRow)
}

object StepsTable : Table("steps") {
    val idRow: Column<UUID> = javaUUID("id")
    val testIdRow: Column<UUID> = javaUUID("test_id") references TestsTable.idRow
    val parentStepIdRow: Column<UUID?> = optReference("parent_step_id", idRow)
    val identifierRow: Column<String> = varchar("identifier", length = 255)
    val nameRow: Column<String> = varchar("name", length = 500)
    val statusRow: Column<String?> = varchar("status", length = 16).nullable()
    val comparisonMismatchRow: Column<Boolean> = bool("comparison_mismatch").default(false)
    val isComparisonStepRow: Column<Boolean> = bool("is_comparison_step").default(false)
    val messageRow: Column<String?> = text("message").nullable()
    val traceRow: Column<String?> = text("trace").nullable()
    val startTimeRow: Column<Instant> = timestamp("start_time")
    val endTimeRow: Column<Instant> = timestamp("end_time")

    override val primaryKey = PrimaryKey(idRow)
}

object StepParametersTable : Table("step_parameters") {
    val stepIdRow: Column<UUID> = (javaUUID("step_id") references StepsTable.idRow).index()
    val nameRow: Column<String> = varchar("name", length = 255)
    val valueRow: Column<String?> = text("value").nullable()
}

object ErrorImagesTable : Table("error_images") {
    val stepIdRow: Column<UUID> = (javaUUID("step_id") references StepsTable.idRow).uniqueIndex()
    val imageRow: Column<ByteArray> = binary("image")
    val createdAtRow: Column<Instant> = timestamp("created_at").clientDefault { Clock.System.now() }
}

object ImageComparisonInfoTable : Table("image_comparison_info") {
    val stepIdRow: Column<UUID> = (javaUUID("step_id") references StepsTable.idRow).uniqueIndex()
    val actualImagePathRow: Column<String> = text("actual_image_path")
    val baselineImagePathRow: Column<String?> = text("baseline_image_path").nullable()
    val diffImagePathRow: Column<String?> = text("diff_image_path").nullable()
}
