#!/bin/bash
# ============================================================
# Trigger Auto-Backup from Main Agent
# Usage: ./trigger_backup.sh "Step Name" "step_id" "description"
# ============================================================

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
SHARED_STATE="${EPUB_SHARED_STATE:-$SCRIPT_DIR/.backup_state}"
TRIGGER_FILE="$SHARED_STATE/auto_backup_trigger.json"
RESPONSE_FILE="$SHARED_STATE/auto_backup_response.json"

step_name="${1:-Unnamed Step}"
step_id="${2:-step_auto_$(date +%s)}"
description="${3:-Auto-triggered step}"

# Create trigger
cat > "$TRIGGER_FILE" <<EOF
{
  "step_name": "$step_name",
  "step_id": "$step_id",
  "description": "$description",
  "requested_at": "$(date -Iseconds)",
  "requested_by": "main_agent"
}
EOF

echo "🎯 Trigger sent for: $step_name ($step_id)"

# Wait for response (max 10 seconds)
for i in {1..20}; do
    if [[ -f "$RESPONSE_FILE" ]]; then
        response=$(cat "$RESPONSE_FILE")
        snapshot_id=$(echo "$response" | python3 -c "import sys,json; print(json.load(sys.stdin).get('snapshot_id',''))")
        echo "✅ Snapshot created: $snapshot_id"
        rm -f "$RESPONSE_FILE"
        exit 0
    fi
    sleep 0.5
done

echo "⚠️ Timeout waiting for auto-backup response"
echo "   Check if daemon is running: python3 auto_backup.py status"
exit 1