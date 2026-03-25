"""
parser.py — SMS NLP Parser
Provides:
  SmsBertParser  : transformer-based (HuggingFace, CPU-only)
  RuleBasedParser: regex fallback (always available, no model download needed)

On first run, SmsBertParser downloads ~400MB of model weights.
If download fails or is slow, it automatically falls back to RuleBasedParser.
"""
import re
import logging
import os

log = logging.getLogger(__name__)

# ── Category keywords ─────────────────────────────────────────────────────────
CATEGORY_RULES = {
    "Food":          r"swiggy|zomato|domino|pizza|restaurant|cafe|biryani|mcdonalds|kfc|food|dunkin|barbeque",
    "Travel":        r"uber|ola|rapido|irctc|bus|train|flight|travel|metro|cab|redbus|makemytrip|goibibo",
    "Shopping":      r"amazon|flipkart|myntra|ajio|meesho|nykaa|snapdeal|mall|mart|store|retail|reliance",
    "Utilities":     r"electricity|water|gas|internet|broadband|wifi|bill|utility|bsnl|airtel|jio|vodafone",
    "Healthcare":    r"hospital|doctor|clinic|pharmacy|medicine|health|medical|apollo|practo|1mg",
    "Entertainment": r"netflix|hotstar|spotify|prime|cinema|movie|pvr|inox|game|entertainment|bookmyshow",
    "Education":     r"school|college|university|course|udemy|fees|education|tuition|byju|unacademy",
}


# ── Rule-Based Parser ─────────────────────────────────────────────────────────
class RuleBasedParser:
    AMOUNT_RE   = re.compile(r"(?:Rs\.?|INR|₹)\s*([\d,]+(?:\.\d{1,2})?)", re.IGNORECASE)
    MERCHANT_RE = re.compile(
        r"(?:to|at|paid to|transferred to)\s+([A-Za-z0-9 &._\-]{2,40}?)"
        r"(?:\s+(?:via|on|ref|upi|\d)|$)", re.IGNORECASE)
    CREDIT_RE   = re.compile(r"credited|received|credit|added|deposited", re.IGNORECASE)
    UPI_RE      = {
        "gpay":    re.compile(r"googlepay|gpay",   re.IGNORECASE),
        "phonepe": re.compile(r"phonepe",          re.IGNORECASE),
        "paytm":   re.compile(r"paytm",            re.IGNORECASE),
        "bhim":    re.compile(r"bhim",             re.IGNORECASE),
    }

    def parse(self, sms: str) -> dict | None:
        amt_m = self.AMOUNT_RE.search(sms)
        if not amt_m:
            return None
        try:
            amount = float(amt_m.group(1).replace(",", ""))
        except ValueError:
            return None

        merchant = "Unknown"
        m_match = self.MERCHANT_RE.search(sms)
        if m_match:
            merchant = m_match.group(1).strip()

        is_credit = bool(self.CREDIT_RE.search(sms))
        upi_app   = self._detect_upi(sms)
        category  = self.categorise(merchant, sms)

        return {
            "amount":   amount,
            "merchant": merchant,
            "type":     "credit" if is_credit else "debit",
            "upi_app":  upi_app,
            "category": category,
        }

    def categorise(self, merchant: str, text: str = "") -> str:
        combined = (merchant + " " + text).lower()
        for cat, pattern in CATEGORY_RULES.items():
            if re.search(pattern, combined, re.IGNORECASE):
                return cat
        return "Other"

    def _detect_upi(self, sms: str) -> str:
        for name, pat in self.UPI_RE.items():
            if pat.search(sms):
                return name
        return "other"


# ── BERT-Based Parser ─────────────────────────────────────────────────────────
class SmsBertParser(RuleBasedParser):
    """
    Uses a lightweight distilbert NER model to extract merchant entities.
    Falls back to rule-based for amount/UPI/category detection.

    Uses distilbert-base-NER (~250MB) instead of bert-base-NER (~400MB)
    for faster startup and less memory usage.
    Force CPU to avoid CUDA dependency issues in Docker.
    """

    # Set cache dir so models are stored in a predictable location
    _CACHE_DIR = os.environ.get("HF_HOME", "/app/models")

    def __init__(self):
        import torch
        from transformers import pipeline

        # Force CPU — no GPU needed for this use case
        os.environ["TOKENIZERS_PARALLELISM"] = "false"
        device = -1  # -1 = CPU in HuggingFace pipeline

        log.info("Loading NER pipeline on CPU (this may take a moment on first run)...")
        self.ner = pipeline(
            "ner",
            model="dslim/distilbert-NER",   # lighter than bert-base-NER
            aggregation_strategy="simple",
            device=device,
            model_kwargs={"cache_dir": self._CACHE_DIR},
        )
        log.info("NER model loaded successfully")

        # Use rule-based categorisation only (no zero-shot — too heavy for Docker)
        self.ner_ready = True

    def parse(self, sms: str) -> dict | None:
        # Amount, UPI, category from fast regex
        base = super().parse(sms)
        if base is None:
            return None

        # Improve merchant name via NER
        if self.ner_ready:
            try:
                entities = self.ner(sms[:256])   # limit input length
                orgs = [
                    e["word"].replace("##", "").strip()
                    for e in entities
                    if e.get("entity_group") in ("ORG", "PER") and e.get("score", 0) > 0.7
                ]
                if orgs:
                    base["merchant"] = orgs[0]
                    # Re-run category with improved merchant name
                    base["category"] = self.categorise(orgs[0], sms)
            except Exception as e:
                log.warning(f"NER inference failed (using regex result): {e}")

        return base