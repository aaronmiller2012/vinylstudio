#!/usr/bin/env bash
# Sourced by Android qualification; never disable signed repository verification.
install_emulator_deps_from_ubuntu() (
    local workspace rc=0
    workspace=$(mktemp -d "${TMPDIR:-/tmp}/vinyl-ubuntu-apt.XXXXXXXX") || return 1
    trap 'rc=$?; sudo rm -rf -- "$workspace" || true; exit "$rc"' EXIT
    chmod 755 "$workspace" || return 1
    mkdir -m 755 "$workspace/lists" || return 1
    cat > "$workspace/ubuntu.list" <<'LIST'
deb [arch=amd64 signed-by=/usr/share/keyrings/ubuntu-archive-keyring.gpg] https://archive.ubuntu.com/ubuntu noble main universe
deb [arch=amd64 signed-by=/usr/share/keyrings/ubuntu-archive-keyring.gpg] https://archive.ubuntu.com/ubuntu noble-updates main universe
deb [arch=amd64 signed-by=/usr/share/keyrings/ubuntu-archive-keyring.gpg] https://security.ubuntu.com/ubuntu noble-security main universe
LIST
    local -a apt_options=(-o Acquire::Retries=3
        -o "Dir::Etc::sourcelist=$workspace/ubuntu.list" -o Dir::Etc::sourceparts=-
        -o "Dir::State::lists=$workspace/lists")
    sudo apt-get "${apt_options[@]}" -o APT::Update::Error-Mode=any update &&
        sudo apt-get "${apt_options[@]}" install -y --no-install-recommends "$@"
)
install_android_emulator_deps() (
    if sudo apt-get -o Acquire::Retries=3 -o APT::Update::Error-Mode=any update &&
        sudo apt-get -o Acquire::Retries=3 install -y --no-install-recommends "$@"; then
        return 0
    fi
    # The pinned GitHub runner is Ubuntu 24.04 amd64. Do not silently mix distributions.
    . /etc/os-release
    if [[ "$ID" != ubuntu || "${VERSION_CODENAME:-}" != noble ||
          "$(dpkg --print-architecture)" != amd64 ||
          ! -r /usr/share/keyrings/ubuntu-archive-keyring.gpg ]]; then
        echo 'Native dependency install failed; signed Noble fallback not applicable.' >&2
        return 1
    fi
    echo 'Configured apt sources failed; retrying with isolated signed Ubuntu Noble sources.' >&2
    install_emulator_deps_from_ubuntu "$@"
)
