"""
FinSight AI — ML Service
Flask REST API for UPI SMS parsing.

By default uses RuleBasedParser (regex, instant startup, no download).
Set USE_BERT=true environment variable to enable BERT NER model (~250MB download on first run).
"""
from flask import Flask, request, jsonify
from flask_cors import CORS
import re, logging, os
from parser import SmsBertParser, RuleBasedParser

app = Flask(__name__)
CORS(app)

logging.basicConfig(
    level=logging.INFO,
    format="%(asctime)s [%(levelname)s] %(message)s",
    handlers=[logging.StreamHandler(), logging.FileHandler("ml_service.log")]
)
log = logging.getLogger(__name__)

# ── Load parser ───────────────────────────────────────────────────────────────
# Default: RuleBasedParser (fast, no download, works offline)
# Set USE_BERT=true in docker-compose.yml environment to enable BERT NER
USE_BERT = os.environ.get("USE_BERT", "false").lower() == "true"

if USE_BERT:
    try:
        parser = SmsBertParser()
        log.info("BERT NLP parser loaded (distilbert-NER on CPU)")
    except Exception as e:
        log.warning(f"BERT model failed to load ({e}), falling back to rule-based parser")
        parser = RuleBasedParser()
else:
    parser = RuleBasedParser()
    log.info("Using rule-based regex parser (set USE_BERT=true to enable BERT NER)")


@app.route("/health", methods=["GET"])
def health():
    return jsonify({"status": "UP", "parser": type(parser).__name__})


@app.route("/parse", methods=["POST"])
def parse_sms():
    data = request.get_json()
    if not data or "sms_text" not in data:
        return jsonify({"success": False, "error": "sms_text is required"}), 400

    sms_text = data["sms_text"].strip()
    if not sms_text:
        return jsonify({"success": False, "error": "sms_text cannot be empty"}), 400

    log.info(f"Parsing SMS: {sms_text[:80]}...")

    result = parser.parse(sms_text)
    if result:
        log.info(f"Parsed: amount={result['amount']} merchant={result['merchant']} category={result['category']}")
        return jsonify({"success": True, **result})
    else:
        log.warning("Failed to parse SMS")
        return jsonify({"success": False, "error": "Could not extract transaction data"}), 422


@app.route("/categorise", methods=["POST"])
def categorise():
    """Standalone endpoint to classify merchant/text to category."""
    data = request.get_json()
    merchant = data.get("merchant", "")
    text     = data.get("text", "")
    category = parser.categorise(merchant, text)
    return jsonify({"category": category})


if __name__ == "__main__":
    port = int(os.environ.get("ML_PORT", 5000))
    app.run(host="0.0.0.0", port=port, debug=False)