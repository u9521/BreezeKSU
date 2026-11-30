use crate::defs;
use crate::utils::ensure_dir_exists;
use anyhow::{Result, ensure};
use std::path::{Path, PathBuf};

fn profile_path(dir: &str, name: &str) -> Result<PathBuf> {
    // Keep names in one directory and on one line when listed
    ensure!(
        !name.is_empty()
            && name != "."
            && name != ".."
            && !name.chars().any(|c| matches!(c, '/' | '\0' | '\n' | '\r')),
        "Invalid profile name: {name:?}"
    );
    Ok(Path::new(dir).join(name))
}

/// Per-app SELinux rules are gone from the fork: nothing reads the per-app policy files any
/// more. The subcommand keeps its shape, and its `Result`, so a caller that still invokes it
/// exits 0 instead of failing. Module `sepolicy.rule` files are a different path and still load.
#[allow(clippy::unnecessary_wraps)]
pub fn set_sepolicy(_pkg: &str, _policy: String) -> Result<()> {
    Ok(())
}

/// The read side of the same no-op. It prints nothing rather than failing, so
/// `profile get-sepolicy <pkg>` yields an empty string.
#[allow(clippy::unnecessary_wraps)]
pub const fn get_sepolicy(_pkg: &str) -> Result<()> {
    Ok(())
}

// ksud doesn't guarteen the correctness of template, it just save
pub fn set_template(id: &str, template: String) -> Result<()> {
    let template_file = profile_path(defs::PROFILE_TEMPLATE_DIR, id)?;
    ensure_dir_exists(defs::PROFILE_TEMPLATE_DIR)?;
    std::fs::write(template_file, template)?;
    Ok(())
}

pub fn get_template(id: &str) -> Result<()> {
    let template_file = profile_path(defs::PROFILE_TEMPLATE_DIR, id)?;
    let template = std::fs::read_to_string(template_file)?;
    println!("{template}");
    Ok(())
}

pub fn delete_template(id: &str) -> Result<()> {
    let template_file = profile_path(defs::PROFILE_TEMPLATE_DIR, id)?;
    std::fs::remove_file(template_file)?;
    Ok(())
}

pub fn list_templates() -> Result<()> {
    let templates = std::fs::read_dir(defs::PROFILE_TEMPLATE_DIR);
    let Ok(templates) = templates else {
        return Ok(());
    };
    for template in templates {
        let template = template?;
        let template = template.file_name();
        if let Some(template) = template.to_str() {
            println!("{template}");
        }
    }
    Ok(())
}

/// A no-op under its original name, so the two boot-stage call sites next to
/// `module::load_sepolicy_rule()` do not move. That different path still has to run.
#[allow(clippy::unnecessary_wraps)]
pub const fn apply_sepolies() -> Result<()> {
    Ok(())
}
