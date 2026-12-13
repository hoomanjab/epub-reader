#!/bin/bash
# ============================================================
# Backup Agent Helper - Quick CLI for Epub Reader Agent
# ============================================================
# Usage from the main agent's terminal:
#   ./backup_helper.sh pre-check "Step Name" "step_id" "Description" "file1,file2" "prereq1,prereq2"
#   ./backup_helper.sh post-check "Step Name" true "All tests passed"
#   ./backup_helper.sh rollback snap_20241214_123456_abc123
#   ./backup_helper.sh list
# ============================================================

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
BACKUP_AGENT="$SCRIPT_DIR/backup_agent.py"
PROJECT_ROOT="${EPUB_PROJECT_ROOT:-.}"
SHARED_STATE="${EPUB_SHARED_STATE:-$PROJECT_ROOT/.backup_state}"

export PYTHONPATH="$SCRIPT_DIR:$PYTHONPATH"

cmd="$1"
shift

case "$cmd" in
    pre-check)
        step_name="$1"
        step_id="$2"
        description="$3"
        files="${4:-}"
        prereqs="${5:-}"
        expected="${6:-}"
        rollback="${7:-}"
        
        IFS=',' read -ra FILE_ARRAY <<< "$files"
        IFS=',' read -ra PREREQ_ARRAY <<< "$prereqs"
        
        python3 "$BACKUP_AGENT" \
            --project "$PROJECT_ROOT" \
            --state "$SHARED_STATE" \
            pre-check \
            --step-name "$step_name" \
            --step-id "$step_id" \
            --description "$description" \
            --files "${FILE_ARRAY[@]}" \
            --prereqs "${PREREQ_ARRAY[@]}" \
            --expected "$expected" \
            --rollback "$rollback"
        ;;
    
    post-check)
        step_name="$1"
        success="$2"
        notes="${3:-}"
        
        python3 "$BACKUP_AGENT" \
            --project "$PROJECT_ROOT" \
            --state "$SHARED_STATE" \
            post-check \
            --step-name "$step_name" \
            --success "$success" \
            --notes "$notes"
        ;;
    
    rollback)
        snapshot_id="$1"
        python3 "$BACKUP_AGENT" \
            --project "$PROJECT_ROOT" \
            --state "$SHARED_STATE" \
            rollback \
            --snapshot-id "$snapshot_id"
        ;;
    
    list)
        python3 "$BACKUP_AGENT" \
            --project "$PROJECT_ROOT" \
            --state "$SHARED_STATE" \
            list
        ;;
    
    example)
        python3 "$BACKUP_AGENT" example
        ;;
    
    *)
        echo "Usage: $0 {pre-check|post-check|rollback|list|example}"
        echo ""
        echo "Examples:"
        echo "  $0 pre-check \"EPUB Parser\" step_03 \"Implement parser\" \"src/parser/epub.py\" \"step_02\""
        echo "  $0 post-check \"EPUB Parser\" true \"All validation passed\""
        echo "  $0 rollback snap_20241214_123456_abc123"
        echo "  $0 list"
        echo "  $0 example"
        exit 1
        ;;
esac