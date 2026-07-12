from ..config import settings
from ..llm import get_llm, llm_available
from ..schemas import PromoCopy, PromoCopyRequest


def generate(req: PromoCopyRequest) -> PromoCopy:
    products = ", ".join(req.products) if req.products else "our farm-fresh dairy range"

    if not llm_available():
        return PromoCopy(
            title="Fresh from the farm! 🐄",
            body=f"Enjoy {products} delivered to your door. Order now for farm-fresh goodness.",
        )

    prompt = (
        f"Write a short marketing push notification for {settings.brand_name}, a farm-fresh "
        f"dairy delivery brand.\n"
        f"Occasion: {req.occasion or 'general promotion'}\n"
        f"Featured products: {products}\n"
        f"Tone: {req.tone}\n"
        "Keep the title under 50 characters and the body to 1-2 sentences with a clear "
        "call to action. Indian audience; you may use ₹ and a tasteful emoji."
    )

    structured = get_llm().with_structured_output(PromoCopy)
    return structured.invoke(prompt)
