package erp.infrastructure

final case class AppConfig(
    port: Int,
    supabaseUrl: String,
    supabaseAnonKey: String,
    supabaseServiceRoleKey: String,
    supabaseJwtSecret: String,
    authRequired: Boolean,
    databaseUrl: String
)

object AppConfig:
  def load: AppConfig =
    AppConfig(
      port = sys.env.get("PORT").flatMap(_.toIntOption).getOrElse(8080),
      supabaseUrl = sys.env.getOrElse("SUPABASE_URL", ""),
      supabaseAnonKey = sys.env.getOrElse("SUPABASE_ANON_KEY", ""),
      supabaseServiceRoleKey = sys.env.getOrElse("SUPABASE_SERVICE_ROLE_KEY", ""),
      supabaseJwtSecret = sys.env.getOrElse("SUPABASE_JWT_SECRET", ""),
      authRequired = sys.env.get("AUTH_REQUIRED").exists(_.equalsIgnoreCase("true")),
      databaseUrl = sys.env.getOrElse("DATABASE_URL", "")
    )
