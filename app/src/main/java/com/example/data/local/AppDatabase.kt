package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom

@Database(
    entities = [
        UserEntity::class,
        PostEntity::class,
        SavedPostEntity::class,
        GroupEntity::class,
        GroupMemberEntity::class,
        GroupMessageEntity::class,
        BlockedUserEntity::class,
        ReportEntity::class,
        PostLikeEntity::class,
        PostCommentEntity::class,
        RitualServiceEntity::class,
        RitualRequestEntity::class,
        DirectMessageEntity::class,
        AppNotificationEntity::class,
        ScheduledMessageEntity::class
    ],
    version = 14,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun vigiliaDao(): VigiliaDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `post_likes` (`userId` TEXT NOT NULL, `postId` TEXT NOT NULL, `likedAt` INTEGER NOT NULL, PRIMARY KEY(`userId`, `postId`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `post_comments` (`id` TEXT NOT NULL, `postId` TEXT NOT NULL, `authorId` TEXT NOT NULL, `content` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
                )
                db.execSQL(
                    "UPDATE `groups` SET `name` = 'Umbrae Sacrae', `description` = 'Círculo cerrado para reuniones y compartir información.', `createdAt` = (SELECT MAX(createdAt) + 1000 FROM `groups`) WHERE `id` = 'group_sur_lunar'"
                )
                db.execSQL(
                    "UPDATE `groups` SET `description` = 'Intercambio de tiradas, dudas de lectura y análisis de arcanos.' WHERE `id` = 'group_mesa_tarot'"
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `users` ADD COLUMN `coverUri` TEXT")
                db.execSQL("ALTER TABLE `users` ADD COLUMN `linksJson` TEXT NOT NULL DEFAULT '[]'")
                db.execSQL(
                    "UPDATE `users` SET `coverUri` = 'drawable://img_seed_altar', `linksJson` = '[\"https://cuaderno.vigilia.org/herbario\"]' WHERE `id` = 'user_selene'"
                )
                val now = System.currentTimeMillis()
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO `posts`
                    (`id`, `authorId`, `category`, `content`, `imageUrisJson`, `repostOfPostId`, `originalAuthorId`, `originalAuthorAlias`, `quoteComment`, `targetGroupId`, `createdAt`, `updatedAt`)
                    VALUES
                    ('post_crowley', 'user_selene', 'Reflexión', '¿Sabías que Crowley fue uno de los pioneros de la mano izquierda, pero él jamás perteneció? Simplemente fue uno de los primeros que pensaron de forma diferente a los de la mano derecha.', '[]', NULL, NULL, NULL, NULL, NULL, $now, NULL)
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    UPDATE `posts`
                    SET `category` = 'Tarot',
                        `content` = 'El Hierofante (Arcano V): representa la tradición, el estudio profundo y el puente entre lo simbólico y la práctica.\n\nSignificado: invita a buscar guía con criterio, sostener tus valores éticos y aprender de una enseñanza viva antes de improvisar.'
                    WHERE `id` = 'post_3'
                    """.trimIndent()
                )
                db.execSQL("UPDATE `users` SET `avatarUri` = 'drawable://img_avatar_gata_bruja' WHERE `id` IN ('user_selene', 'user_bruma', 'user_coral') AND `avatarUri` IS NULL")
                db.execSQL("UPDATE `users` SET `avatarUri` = 'drawable://img_avatar_gato_brujo' WHERE `id` = 'user_mateo' AND `avatarUri` IS NULL")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "UPDATE `posts` SET `content` = REPLACE(REPLACE(`content`, '\\n', char(10)), '/n', char(10))"
                )
                db.execSQL(
                    "UPDATE `posts` SET `category` = 'General' WHERE `category` IN ('Reflexión', 'Pregunta')"
                )
                db.execSQL(
                    "UPDATE `posts` SET `category` = 'Información' WHERE `category` = 'Hierbas'"
                )
                db.execSQL(
                    "UPDATE `posts` SET `category` = 'Rituales' WHERE `category` IN ('Ritual', 'Conjuro')"
                )
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `users` ADD COLUMN `followersCount` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `users` ADD COLUMN `followingCount` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE `users` SET `followersCount` = 128, `followingCount` = 46 WHERE `id` = 'user_selene'")
                db.execSQL("UPDATE `users` SET `followersCount` = 94, `followingCount` = 38 WHERE `id` = 'user_mateo'")
                db.execSQL("UPDATE `users` SET `followersCount` = 81, `followingCount` = 52 WHERE `id` = 'user_bruma'")
                db.execSQL("UPDATE `users` SET `followersCount` = 63, `followingCount` = 29 WHERE `id` = 'user_coral'")
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `group_messages` ADD COLUMN `replyToMessageId` TEXT")
                db.execSQL("ALTER TABLE `group_messages` ADD COLUMN `replyToSenderAlias` TEXT")
                db.execSQL("ALTER TABLE `group_messages` ADD COLUMN `replyToPreview` TEXT")
                db.execSQL("ALTER TABLE `group_messages` ADD COLUMN `reactionsJson` TEXT NOT NULL DEFAULT '{}'")
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `users` ADD COLUMN `role` TEXT NOT NULL DEFAULT 'client'")
                db.execSQL("UPDATE `users` SET `role` = 'practitioner' WHERE `id` IN ('user_selene', 'user_mateo', 'user_bruma')")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ritual_services` (
                        `id` TEXT NOT NULL,
                        `practitionerId` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `ritualType` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `priceClp` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ritual_requests` (
                        `id` TEXT NOT NULL,
                        `serviceId` TEXT NOT NULL,
                        `serviceTitle` TEXT NOT NULL,
                        `ritualType` TEXT NOT NULL,
                        `practitionerId` TEXT NOT NULL,
                        `clientId` TEXT NOT NULL,
                        `priceClp` INTEGER NOT NULL,
                        `note` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                val now = System.currentTimeMillis()
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO `ritual_services` (`id`, `practitionerId`, `title`, `ritualType`, `description`, `priceClp`, `createdAt`, `updatedAt`) VALUES
                    ('ritual_1', 'user_selene', 'Limpieza de hogar con hierbas y sahumerio', 'Limpieza', 'Sahumerio guiado a distancia y orientación para despejar espacios cargados.', 22000, ${now - 3600_000L * 5}, NULL),
                    ('ritual_2', 'user_mateo', 'Lectura profunda de Tarot (3 preguntas)', 'Tarot', 'Tirada detallada con análisis simbólico y registro escrito de cada arcano.', 18000, ${now - 3600_000L * 4}, NULL),
                    ('ritual_3', 'user_bruma', 'Ritual de protección personal y resguardo', 'Protección', 'Trabajo de resguardo energético con vela consagrada e informe del proceso.', 28000, ${now - 3600_000L * 3}, NULL),
                    ('ritual_4', 'user_selene', 'Apertura de caminos y claridad laboral', 'Apertura', 'Ritual enfocado en destrabar proyectos estancados y ordenar nuevas oportunidades.', 32000, ${now - 3600_000L * 2}, NULL),
                    ('ritual_5', 'user_bruma', 'Armonización y endulzamiento de vínculo', 'Amor', 'Trabajo suave para propiciar diálogo sereno y cuidado mutuo sin imposiciones.', 35000, ${now - 3600_000L}, NULL),
                    ('ritual_6', 'user_mateo', 'Ritual de prosperidad y orden económico', 'Prosperidad', 'Sesión combinada de lectura estratégica y trabajo simbólico de abundancia.', 25000, $now, NULL)
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `direct_messages` (
                        `id` TEXT NOT NULL,
                        `conversationKey` TEXT NOT NULL,
                        `senderId` TEXT NOT NULL,
                        `recipientId` TEXT NOT NULL,
                        `content` TEXT NOT NULL,
                        `imageUri` TEXT,
                        `replyToMessageId` TEXT,
                        `replyToSenderAlias` TEXT,
                        `replyToPreview` TEXT,
                        `isRead` INTEGER NOT NULL DEFAULT 0,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                val now = System.currentTimeMillis()
                val keyMateo = "user_mateo__user_selene"
                val keyBruma = "user_bruma__user_selene"
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO `direct_messages`
                    (`id`, `conversationKey`, `senderId`, `recipientId`, `content`, `imageUri`, `replyToMessageId`, `replyToSenderAlias`, `replyToPreview`, `isRead`, `createdAt`) VALUES
                    ('dm_seed_1', '$keyMateo', 'user_mateo', 'user_selene', 'Hola Selene, vi tu apunte sobre secado de manzanilla. ¿Me pasas luego cuánto tiempo la ventilaste antes de enfrascar?', NULL, NULL, NULL, NULL, 1, ${now - 3600_000L * 4}),
                    ('dm_seed_2', '$keyMateo', 'user_selene', 'user_mateo', 'Hola Mateo, claro: fueron 10 días a la sombra con ventilación cruzada y frasco bien seco.', NULL, 'dm_seed_1', 'mateo_tarot', 'Hola Selene, vi tu apunte sobre secado de manzanilla...', 1, ${now - 3600_000L * 3}),
                    ('dm_seed_3', '$keyMateo', 'user_mateo', 'user_selene', 'Buenísimo, gracias. Esta semana lo pruebo con romero.', NULL, NULL, NULL, NULL, 0, ${now - 25 * 60_000L}),
                    ('dm_seed_4', '$keyBruma', 'user_bruma', 'user_selene', 'Cuando quieras coordinamos horario para la próxima reunión de Umbrae Sacrae.', NULL, NULL, NULL, NULL, 1, ${now - 24 * 3600_000L})
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `group_messages` ADD COLUMN `editedAt` INTEGER")
                db.execSQL("ALTER TABLE `direct_messages` ADD COLUMN `editedAt` INTEGER")
            }
        }

        private val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `reports` ADD COLUMN `status` TEXT NOT NULL DEFAULT 'pending'")
                db.execSQL("ALTER TABLE `reports` ADD COLUMN `resolvedAt` INTEGER")
                db.execSQL("ALTER TABLE `reports` ADD COLUMN `resolvedByUserId` TEXT")
                db.execSQL("ALTER TABLE `reports` ADD COLUMN `resolutionNote` TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `app_notifications` (
                        `id` TEXT NOT NULL,
                        `recipientUserId` TEXT NOT NULL,
                        `type` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `body` TEXT NOT NULL,
                        `actorId` TEXT,
                        `targetRoute` TEXT NOT NULL,
                        `isRead` INTEGER NOT NULL DEFAULT 0,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `users` ADD COLUMN `verificationStatus` TEXT NOT NULL DEFAULT 'none'")
                db.execSQL("ALTER TABLE `users` ADD COLUMN `verificationSpecialty` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `users` ADD COLUMN `verificationNote` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `users` ADD COLUMN `verifiedAt` INTEGER")
                db.execSQL("ALTER TABLE `ritual_services` ADD COLUMN `durationMinutes` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `ritual_services` ADD COLUMN `modality` TEXT NOT NULL DEFAULT 'Online'")
            }
        }

        private val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `users` ADD COLUMN `availabilityJson` TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_13_14 = object : Migration(13, 14) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `group_messages` ADD COLUMN `audioUri` TEXT")
                db.execSQL("ALTER TABLE `group_messages` ADD COLUMN `audioDurationMs` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `direct_messages` ADD COLUMN `audioUri` TEXT")
                db.execSQL("ALTER TABLE `direct_messages` ADD COLUMN `audioDurationMs` INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `scheduled_messages` (
                        `id` TEXT NOT NULL,
                        `ownerUserId` TEXT NOT NULL,
                        `targetType` TEXT NOT NULL,
                        `targetId` TEXT NOT NULL,
                        `targetAlias` TEXT NOT NULL,
                        `content` TEXT NOT NULL,
                        `imageUri` TEXT,
                        `audioUri` TEXT,
                        `audioDurationMs` INTEGER NOT NULL DEFAULT 0,
                        `replyToMessageId` TEXT,
                        `replyToSenderAlias` TEXT,
                        `replyToPreview` TEXT,
                        `scheduledAtMillis` INTEGER NOT NULL,
                        `status` TEXT NOT NULL DEFAULT 'pending',
                        `workId` TEXT,
                        `errorMessage` TEXT,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "vigilia_community.db"
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8,
                        MIGRATION_8_9,
                        MIGRATION_9_10,
                        MIGRATION_10_11,
                        MIGRATION_11_12,
                        MIGRATION_12_13,
                        MIGRATION_13_14
                    )
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

object PasswordSecurity {
    fun generateSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
    }

    fun hashPassword(password: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val input = "$salt:$password".toByteArray(Charsets.UTF_8)
        val hashed = digest.digest(input)
        return hashed.joinToString("") { "%02x".format(it) }
    }

    fun verify(password: String, salt: String, expectedHash: String): Boolean {
        return hashPassword(password, salt) == expectedHash
    }
}

object JsonStringListCodec {
    fun encode(items: List<String>): String {
        val arr = JSONArray()
        items.forEach { arr.put(it) }
        return arr.toString()
    }

    fun decode(json: String?): List<String> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val value = arr.optString(i)
                    if (value.isNotBlank()) add(value)
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}

object JsonReactionsCodec {
    fun encode(reactions: Map<String, List<String>>): String {
        val root = JSONObject()
        reactions.forEach { (emoji, userIds) ->
            val distinctUsers = userIds.filter { it.isNotBlank() }.distinct()
            if (emoji.isNotBlank() && distinctUsers.isNotEmpty()) {
                val arr = JSONArray()
                distinctUsers.forEach { arr.put(it) }
                root.put(emoji, arr)
            }
        }
        return root.toString()
    }

    fun decode(json: String?): Map<String, List<String>> {
        if (json.isNullOrBlank()) return emptyMap()
        return try {
            val root = JSONObject(json)
            val result = linkedMapOf<String, List<String>>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val emoji = keys.next()
                val arr = root.optJSONArray(emoji) ?: continue
                val users = buildList {
                    for (i in 0 until arr.length()) {
                        val uid = arr.optString(i)
                        if (uid.isNotBlank()) add(uid)
                    }
                }.distinct()
                if (users.isNotEmpty()) {
                    result[emoji] = users
                }
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun toggleReaction(json: String?, emoji: String, userId: String): String {
        val current = decode(json).toMutableMap()
        val existingUsers = current[emoji].orEmpty().toMutableList()
        if (userId in existingUsers) {
            existingUsers.removeAll { it == userId }
        } else {
            existingUsers.add(userId)
        }
        if (existingUsers.isEmpty()) {
            current.remove(emoji)
        } else {
            current[emoji] = existingUsers.distinct()
        }
        return encode(current)
    }
}

object SeedData {
    const val DEMO_USER_ID = "user_selene"

    suspend fun ensureSeeded(dao: VigiliaDao) = withContext(Dispatchers.IO) {
        if (dao.getUserById(DEMO_USER_ID) != null) return@withContext

        val now = System.currentTimeMillis()
        val hour = 3_600_000L
        val day = 24 * hour

        val demoSalt = PasswordSecurity.generateSalt()
        val mateoSalt = PasswordSecurity.generateSalt()
        val brumaSalt = PasswordSecurity.generateSalt()
        val coralSalt = PasswordSecurity.generateSalt()

        val users = listOf(
            UserEntity(
                id = DEMO_USER_ID,
                email = "selene@vigilia.local",
                passwordHash = PasswordSecurity.hashPassword("vigilia2026", demoSalt),
                passwordSalt = demoSalt,
                alias = "selene_hierbas",
                bio = "Recolectora urbana, cuadernos de herbolaria cotidiana e infusiones nocturnas.",
                practice = "Herbolaria tradicional",
                role = "practitioner",
                avatarUri = "drawable://img_avatar_gata_bruja",
                coverUri = "drawable://img_seed_altar",
                linksJson = JsonStringListCodec.encode(listOf("https://cuaderno.vigilia.org/herbario")),
                followersCount = 128,
                followingCount = 46,
                createdAt = now - 30 * day,
                verificationStatus = "verified",
                verificationSpecialty = "Herbolaria y mentoría práctica",
                verificationNote = "Más de 6 años guiando talleres de herbolaria cotidiana y acompañamiento ético.",
                verifiedAt = now - 14 * day
            ),
            UserEntity(
                id = "user_mateo",
                email = "mateo@vigilia.local",
                passwordHash = PasswordSecurity.hashPassword("vigilia2026", mateoSalt),
                passwordSalt = mateoSalt,
                alias = "mateo_tarot",
                bio = "Lectura de arcanos sin adornos, bitácora de tiradas semanales y simbología.",
                practice = "Tarot y estudio simbólico",
                role = "practitioner",
                avatarUri = "drawable://img_avatar_gato_brujo",
                followersCount = 94,
                followingCount = 38,
                createdAt = now - 25 * day,
                verificationStatus = "verified",
                verificationSpecialty = "Tarot terapéutico y lectura simbólica",
                verificationNote = "Formación en simbología clásica y más de 200 lecturas acompañadas.",
                verifiedAt = now - 10 * day
            ),
            UserEntity(
                id = "user_bruma",
                email = "bruma@vigilia.local",
                passwordHash = PasswordSecurity.hashPassword("vigilia2026", brumaSalt),
                passwordSalt = brumaSalt,
                alias = "bruma_sur",
                bio = "Practicante del hemisferio sur. Velas de cera de abeja, sahumerios suaves y ciclos.",
                practice = "Magia popular del sur",
                role = "practitioner",
                avatarUri = "drawable://img_avatar_gata_bruja",
                followersCount = 81,
                followingCount = 52,
                createdAt = now - 20 * day,
                verificationStatus = "pending",
                verificationSpecialty = "Talleres de velación y ciclos lunares",
                verificationNote = "Facilito círculos presenciales y online en el sur; adjunto enlaces y referencias comunitarias."
            ),
            UserEntity(
                id = "user_coral",
                email = "coral@vigilia.local",
                passwordHash = PasswordSecurity.hashPassword("vigilia2026", coralSalt),
                passwordSalt = coralSalt,
                alias = "coral_ceniza",
                bio = "Anotando recetas de hogar, baños de descarga con laurel y orden en el altar.",
                practice = "Práctica ecléctica",
                role = "client",
                avatarUri = "drawable://img_avatar_gata_bruja",
                followersCount = 63,
                followingCount = 29,
                createdAt = now - 12 * day
            )
        )
        users.forEach { dao.insertUser(it) }

        val posts = listOf(
            PostEntity(
                id = "post_crowley",
                authorId = DEMO_USER_ID,
                category = "General",
                content = "¿Sabías que Crowley fue uno de los pioneros de la mano izquierda, pero él jamás perteneció? Simplemente fue uno de los primeros que pensaron de forma diferente a los de la mano derecha.",
                imageUrisJson = "[]",
                repostOfPostId = null,
                originalAuthorId = null,
                originalAuthorAlias = null,
                quoteComment = null,
                targetGroupId = null,
                createdAt = now - 30 * 60_000L,
                updatedAt = null
            ),
            PostEntity(
                id = "post_1",
                authorId = "user_selene",
                category = "Información",
                content = "Secado de otoño en lienzo crudo: romero de jardín, manzanilla dulce y corteza de cedro.\n\nConsejo práctico para que no pierdan aroma: atar en manojos pequeños y dejar a la sombra con ventilación cruzada por 10 días antes de enfrascar. Etiqueta siempre con fecha de cosecha y uso (solo sahumerio o infusión).",
                imageUrisJson = JsonStringListCodec.encode(listOf("drawable://img_seed_herbs")),
                repostOfPostId = null,
                originalAuthorId = null,
                originalAuthorAlias = null,
                quoteComment = null,
                targetGroupId = null,
                createdAt = now - 2 * hour,
                updatedAt = null
            ),
            PostEntity(
                id = "post_2",
                authorId = "user_mateo",
                category = "Rituales",
                content = "Bitácora de escritorio para cierre de semana:\n\n1. Abrir la ventana diez minutos antes de sentarse.\n2. Encender una vela de cera natural sin aroma añadido.\n3. Anotar en papel tres pendientes reales que cierras hoy y uno que sueltas hasta la próxima luna creciente.\n\nLo sencillo se sostiene mejor en el tiempo que cualquier montaje complejo.",
                imageUrisJson = JsonStringListCodec.encode(listOf("drawable://img_seed_altar")),
                repostOfPostId = null,
                originalAuthorId = null,
                originalAuthorAlias = null,
                quoteComment = null,
                targetGroupId = null,
                createdAt = now - 6 * hour,
                updatedAt = null
            ),
            PostEntity(
                id = "post_3",
                authorId = "user_bruma",
                category = "Tarot",
                content = "El Hierofante (Arcano V): representa la tradición, el estudio profundo y el puente entre lo simbólico y la práctica.\n\nSignificado: invita a buscar guía con criterio, sostener tus valores éticos y aprender de una enseñanza viva antes de improvisar.",
                imageUrisJson = "[]",
                repostOfPostId = null,
                originalAuthorId = null,
                originalAuthorAlias = null,
                quoteComment = null,
                targetGroupId = null,
                createdAt = now - 14 * hour,
                updatedAt = null
            ),
            PostEntity(
                id = "post_4",
                authorId = "user_coral",
                category = "Tarot",
                content = "Cuando una lectura sale confusa, casi siempre es porque la pregunta tiene dos preguntas escondidas.\n\nAntes de sacar más cartas, divide la duda en: qué depende de mí esta semana y qué necesito observar sin intervenir.",
                imageUrisJson = "[]",
                repostOfPostId = null,
                originalAuthorId = null,
                originalAuthorAlias = null,
                quoteComment = null,
                targetGroupId = null,
                createdAt = now - day,
                updatedAt = null
            ),
            PostEntity(
                id = "post_5",
                authorId = "user_coral",
                category = "Información",
                content = "Secado de otoño en lienzo crudo: romero de jardín, manzanilla dulce y corteza de cedro.\n\nConsejo práctico para que no pierdan aroma: atar en manojos pequeños y dejar a la sombra con ventilación cruzada por 10 días antes de enfrascar.",
                imageUrisJson = JsonStringListCodec.encode(listOf("drawable://img_seed_herbs")),
                repostOfPostId = "post_1",
                originalAuthorId = "user_selene",
                originalAuthorAlias = "selene_hierbas",
                quoteComment = "Guardo este método tal cual: el año pasado guardé la manzanilla húmeda y se echó a perder el frasco.",
                targetGroupId = null,
                createdAt = now - 90 * 60_000L,
                updatedAt = null
            ),
            PostEntity(
                id = "post_6",
                authorId = "user_mateo",
                category = "General",
                content = "¿Cómo registran sus sueños o tiradas sin acumular diez libretas a medio usar? Estoy pensando en pasar todo a un índice por fecha lunar y tema.",
                imageUrisJson = "[]",
                repostOfPostId = null,
                originalAuthorId = null,
                originalAuthorAlias = null,
                quoteComment = null,
                targetGroupId = null,
                createdAt = now - 2 * day,
                updatedAt = null
            )
        )
        posts.forEach { dao.insertPost(it) }

        // Semilla de likes y comentarios iniciales
        listOf(
            PostLikeEntity("user_mateo", "post_1", now - hour),
            PostLikeEntity("user_bruma", "post_1", now - 45 * 60_000L),
            PostLikeEntity("user_coral", "post_2", now - 3 * hour),
            PostLikeEntity(DEMO_USER_ID, "post_2", now - 2 * hour)
        ).forEach { dao.insertPostLike(it) }

        listOf(
            PostCommentEntity(
                id = "cmt_1",
                postId = "post_1",
                authorId = "user_bruma",
                content = "La ventilación cruzada hace toda la diferencia con la manzanilla. Gran recordatorio lo de etiquetar el frasco.",
                createdAt = now - 50 * 60_000L
            ),
            PostCommentEntity(
                id = "cmt_2",
                postId = "post_2",
                authorId = "user_coral",
                content = "Aplico algo parecido los domingos antes de dormir y ayuda muchísimo a bajar revoluciones.",
                createdAt = now - 4 * hour
            )
        ).forEach { dao.insertComment(it) }

        dao.insertSavedPost(
            SavedPostEntity(
                userId = DEMO_USER_ID,
                postId = "post_3",
                folderName = "General",
                savedAt = now - 5 * hour
            )
        )

        val groups = listOf(
            GroupEntity(
                id = "group_sur_lunar",
                name = "Umbrae Sacrae",
                description = "Círculo cerrado para reuniones y compartir información.",
                focus = "Círculo cerrado",
                isApprovalRequired = true,
                adminId = "user_bruma",
                createdAt = now - 5 * day
            ),
            GroupEntity(
                id = "group_herbario",
                name = "Herbario y Sahumerios",
                description = "Recetas de secado, tinturas de uso externo, resinas y precauciones botánicas reales.",
                focus = "Herbolaria",
                isApprovalRequired = false,
                adminId = DEMO_USER_ID,
                createdAt = now - 10 * day
            ),
            GroupEntity(
                id = "group_mesa_tarot",
                name = "Mesa de Tarot",
                description = "Intercambio de tiradas, dudas de lectura y análisis de arcanos.",
                focus = "Tarot",
                isApprovalRequired = false,
                adminId = "user_mateo",
                createdAt = now - 15 * day
            )
        )
        groups.forEach { dao.insertGroup(it) }

        val members = listOf(
            GroupMemberEntity("group_herbario", DEMO_USER_ID, "admin", "active", now - 15 * day),
            GroupMemberEntity("group_herbario", "user_bruma", "member", "active", now - 12 * day),
            GroupMemberEntity("group_herbario", "user_coral", "member", "active", now - 9 * day),
            GroupMemberEntity("group_mesa_tarot", "user_mateo", "admin", "active", now - 10 * day),
            GroupMemberEntity("group_mesa_tarot", DEMO_USER_ID, "member", "active", now - 8 * day),
            GroupMemberEntity("group_mesa_tarot", "user_coral", "member", "active", now - 5 * day),
            GroupMemberEntity("group_sur_lunar", "user_bruma", "admin", "active", now - 7 * day),
            GroupMemberEntity("group_sur_lunar", "user_coral", "member", "pending", now - 2 * day)
        )
        members.forEach { dao.insertGroupMember(it) }

        val messages = listOf(
            GroupMessageEntity(
                id = "msg_1",
                groupId = "group_herbario",
                senderId = DEMO_USER_ID,
                content = "APUNTE BASE · Regla de oro en el grupo: especificar siempre si una planta es solo para sahumerio/uso externo. Nunca recomendar ingestión de aceites esenciales ni plantas de toxicidad conocida.",
                imageUri = null,
                isPinned = true,
                createdAt = now - 5 * day
            ),
            GroupMessageEntity(
                id = "msg_2",
                groupId = "group_herbario",
                senderId = "user_coral",
                content = "Mezcla suave para ventilar la casa después de visitas pesadas: cáscara seca de naranja, romero y un poco de copal blanco en carbón bien encendido.",
                imageUri = "drawable://img_seed_herbs",
                isPinned = true,
                createdAt = now - 2 * day,
                reactionsJson = JsonReactionsCodec.encode(mapOf("🌿" to listOf(DEMO_USER_ID, "user_bruma")))
            ),
            GroupMessageEntity(
                id = "msg_3",
                groupId = "group_herbario",
                senderId = "user_bruma",
                content = "¿Alguien probó secar eucalipto atado en la regadera? Funciona bien para olor, pero para sahumar prefiero secarlo aparte porque si queda húmedo hace mucho humo.",
                imageUri = null,
                isPinned = false,
                createdAt = now - 3 * hour,
                replyToMessageId = "msg_2",
                replyToSenderAlias = "coral_ceniza",
                replyToPreview = "Mezcla suave para ventilar la casa después de visitas pesadas...",
                reactionsJson = JsonReactionsCodec.encode(mapOf("✨" to listOf("user_coral")))
            ),
            GroupMessageEntity(
                id = "msg_4",
                groupId = "group_mesa_tarot",
                senderId = "user_mateo",
                content = "FIJADO · Formato sugerido al compartir tiradas: 1) Contexto breve, 2) Cartas en orden, 3) Tu propia interpretación inicial antes de pedir otra mirada.",
                imageUri = null,
                isPinned = true,
                createdAt = now - 6 * day
            ),
            GroupMessageEntity(
                id = "msg_5",
                groupId = "group_mesa_tarot",
                senderId = DEMO_USER_ID,
                content = "Hoy trabajé con tres cartas sobre un proyecto laboral: Dos de Oros, Ermitaño y Reina de Bastos. Me quedó clarísimo que primero toca ordenar tiempos antes de aceptar algo nuevo.",
                imageUri = null,
                isPinned = false,
                createdAt = now - 90 * 60_000L,
                reactionsJson = JsonReactionsCodec.encode(mapOf("🕯️" to listOf("user_mateo")))
            ),
            GroupMessageEntity(
                id = "msg_6",
                groupId = "group_sur_lunar",
                senderId = "user_bruma",
                content = "Bienvenidas y bienvenidos a Umbrae Sacrae. Aquí coordinamos fechas de reunión y fijamos la información importante.",
                imageUri = null,
                isPinned = true,
                createdAt = now - 7 * day
            )
        )
        messages.forEach { dao.insertGroupMessage(it) }

        val ritualServices = listOf(
            RitualServiceEntity(
                id = "ritual_1",
                practitionerId = DEMO_USER_ID,
                title = "Limpieza de hogar con hierbas y sahumerio",
                ritualType = "Limpieza",
                description = "Sahumerio guiado a distancia y orientación para despejar espacios cargados.",
                priceClp = 22000,
                createdAt = now - 5 * hour,
                updatedAt = null
            ),
            RitualServiceEntity(
                id = "ritual_2",
                practitionerId = "user_mateo",
                title = "Lectura profunda de Tarot (3 preguntas)",
                ritualType = "Tarot",
                description = "Tirada detallada con análisis simbólico y registro escrito de cada arcano.",
                priceClp = 18000,
                createdAt = now - 4 * hour,
                updatedAt = null
            ),
            RitualServiceEntity(
                id = "ritual_3",
                practitionerId = "user_bruma",
                title = "Ritual de protección personal y resguardo",
                ritualType = "Protección",
                description = "Trabajo de resguardo energético con vela consagrada e informe del proceso.",
                priceClp = 28000,
                createdAt = now - 3 * hour,
                updatedAt = null
            ),
            RitualServiceEntity(
                id = "ritual_4",
                practitionerId = DEMO_USER_ID,
                title = "Apertura de caminos y claridad laboral",
                ritualType = "Apertura",
                description = "Ritual enfocado en destrabar proyectos estancados y ordenar nuevas oportunidades.",
                priceClp = 32000,
                createdAt = now - 2 * hour,
                updatedAt = null
            ),
            RitualServiceEntity(
                id = "ritual_5",
                practitionerId = "user_bruma",
                title = "Armonización y endulzamiento de vínculo",
                ritualType = "Amor",
                description = "Trabajo suave para propiciar diálogo sereno y cuidado mutuo sin imposiciones.",
                priceClp = 35000,
                createdAt = now - hour,
                updatedAt = null
            ),
            RitualServiceEntity(
                id = "ritual_6",
                practitionerId = "user_mateo",
                title = "Ritual de prosperidad y orden económico",
                ritualType = "Prosperidad",
                description = "Sesión combinada de lectura estratégica y trabajo simbólico de abundancia.",
                priceClp = 25000,
                createdAt = now - 30 * 60_000L,
                updatedAt = null
            ),
            RitualServiceEntity(
                id = "service_mentoria_1",
                practitionerId = DEMO_USER_ID,
                title = "Mentoría 1:1 de herbolaria práctica",
                ritualType = "Mentoría",
                description = "Acompañamiento personalizado para diseñar tu botiquín herbal, secado seguro y bitácora de práctica.",
                priceClp = 35000,
                createdAt = now - 25 * 60_000L,
                updatedAt = null,
                durationMinutes = 60,
                modality = "Online"
            ),
            RitualServiceEntity(
                id = "service_lectura_1",
                practitionerId = "user_mateo",
                title = "Lectura integral de arcanos y cierre",
                ritualType = "Lectura",
                description = "Sesión en vivo o audio con análisis profundo de tu situación actual y registro escrito.",
                priceClp = 24000,
                createdAt = now - 20 * 60_000L,
                updatedAt = null,
                durationMinutes = 45,
                modality = "Online"
            ),
            RitualServiceEntity(
                id = "service_taller_1",
                practitionerId = "user_bruma",
                title = "Taller práctico de velas e intención lunar",
                ritualType = "Taller",
                description = "Encuentro en grupo reducido con guía PDF, materiales básicos y espacio abierto de preguntas.",
                priceClp = 20000,
                createdAt = now - 15 * 60_000L,
                updatedAt = null,
                durationMinutes = 90,
                modality = "Online / Presencial"
            )
        )
        ritualServices.forEach { dao.insertRitualService(it) }

        val dmSeed = listOf(
            DirectMessageEntity(
                id = "dm_seed_1",
                conversationKey = "user_mateo__user_selene",
                senderId = "user_mateo",
                recipientId = DEMO_USER_ID,
                content = "Hola Selene, vi tu apunte sobre secado de manzanilla. ¿Me pasas luego cuánto tiempo la ventilaste antes de enfrascar?",
                imageUri = null,
                isRead = true,
                createdAt = now - 4 * hour
            ),
            DirectMessageEntity(
                id = "dm_seed_2",
                conversationKey = "user_mateo__user_selene",
                senderId = DEMO_USER_ID,
                recipientId = "user_mateo",
                content = "Hola Mateo, claro: fueron 10 días a la sombra con ventilación cruzada y frasco bien seco.",
                imageUri = null,
                replyToMessageId = "dm_seed_1",
                replyToSenderAlias = "mateo_tarot",
                replyToPreview = "Hola Selene, vi tu apunte sobre secado de manzanilla...",
                isRead = true,
                createdAt = now - 3 * hour
            ),
            DirectMessageEntity(
                id = "dm_seed_3",
                conversationKey = "user_mateo__user_selene",
                senderId = "user_mateo",
                recipientId = DEMO_USER_ID,
                content = "Buenísimo, gracias. Esta semana lo pruebo con romero.",
                imageUri = null,
                isRead = false,
                createdAt = now - 25 * 60_000L
            ),
            DirectMessageEntity(
                id = "dm_seed_4",
                conversationKey = "user_bruma__user_selene",
                senderId = "user_bruma",
                recipientId = DEMO_USER_ID,
                content = "Cuando quieras coordinamos horario para la próxima reunión de Umbrae Sacrae.",
                imageUri = null,
                isRead = true,
                createdAt = now - day
            )
        )
        dmSeed.forEach { dao.insertDirectMessage(it) }
    }
}
